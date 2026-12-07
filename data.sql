USE couponsettlementlabdb;

-- 1번 이벤트가 아직 없을 경우 대비 (이미 있으면 자동 건너뜀)
INSERT IGNORE INTO coupon_events (id, title, status, total_quantity, remaining_quantity, starts_at, ends_at)
VALUES (1, '선착순 특별 쿠폰 이벤트', 'OPEN', 500, 300, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY));

DELIMITER $$

DROP PROCEDURE IF EXISTS seed_coupon_smoke_data$$
CREATE PROCEDURE seed_coupon_smoke_data(IN p_count INT)
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_issue_id BIGINT;
    DECLARE v_task_status VARCHAR(20);
    DECLARE v_retry_count INT;
    DECLARE v_next_retry_at DATETIME;
    DECLARE v_last_error VARCHAR(500);

    WHILE i <= p_count DO
        INSERT INTO coupon_issues (
            coupon_event_id,
            user_id,
            idempotency_key,
            strategy,
            status,
            issued_at
        )
        VALUES (
            1,
            10000 + i,
            CONCAT('smoke-idem-', i, '-', UUID()),
            IF(i % 2 = 0, 'REDIS_ATOMIC', 'PESSIMISTIC_LOCK'),
            'ISSUED',
            DATE_SUB(NOW(), INTERVAL (p_count - i) SECOND)
        );

        SET v_issue_id = LAST_INSERT_ID();

        IF i % 5 = 0 THEN
            SET v_task_status = 'FAILED';
            SET v_retry_count = 1;
            SET v_next_retry_at = DATE_SUB(NOW(), INTERVAL 10 SECOND);
            SET v_last_error = '외부 정산 API 타임아웃 (시뮬레이션)';
        ELSEIF i % 7 = 0 THEN
            SET v_task_status = 'PENDING';
            SET v_retry_count = 0;
            SET v_next_retry_at = DATE_SUB(NOW(), INTERVAL 5 SECOND);
            SET v_last_error = NULL;
        ELSE
            SET v_task_status = 'COMPLETED';
            SET v_retry_count = 0;
            SET v_next_retry_at = NULL;
            SET v_last_error = NULL;
        END IF;

        INSERT INTO settlement_tasks (
            coupon_issue_id,
            task_type,
            status,
            retry_count,
            next_retry_at,
            last_error,
            created_at,
            updated_at
        )
        VALUES (
            v_issue_id,
            'SETTLEMENT_SYNC',
            v_task_status,
            v_retry_count,
            v_next_retry_at,
            v_last_error,
            DATE_SUB(NOW(), INTERVAL (p_count - i) SECOND),
            DATE_SUB(NOW(), INTERVAL (p_count - i) SECOND)
        );

        SET i = i + 1;
    END WHILE;
END$$

DELIMITER ;

CALL seed_coupon_smoke_data(200);

SELECT status, COUNT(*) AS task_count
FROM couponsettlementlabdb.settlement_tasks
GROUP BY status;

-- 테스트재시작용도
#
# USE couponsettlementlabdb;
#
# -- 1) 기존 스모크 테스트 정산 태스크 및 발급 내역만 삭제 (외래키 순서 준수)
# DELETE st
# FROM settlement_tasks st
# JOIN coupon_issues ci ON st.coupon_issue_id = ci.id
# WHERE ci.idempotency_key LIKE 'smoke-idem-%';
#
# DELETE FROM coupon_issues
# WHERE idempotency_key LIKE 'smoke-idem-%';
#
# -- 2) 200건 다시 적재
# CALL seed_coupon_smoke_data(200);
#
# -- 3) 상태별 건수 확인
# SELECT status, COUNT(*) AS task_count
# FROM settlement_tasks
# GROUP BY status;