-- 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
ALTER TABLE aps_work_order ADD COLUMN revision BIGINT NOT NULL DEFAULT 0;

ALTER TABLE aps_operation_report
    ADD COLUMN request_no VARCHAR(32),
    ADD COLUMN operator_id BIGINT,
    ADD COLUMN before_revision BIGINT,
    ADD COLUMN total_good INT,
    ADD COLUMN total_defect INT,
    ADD COLUMN decision VARCHAR(20),
    ADD COLUMN operation_minutes INT,
    ADD CONSTRAINT uk_aps_report_submission UNIQUE (operator_id, request_no);

CREATE INDEX idx_order_report_id ON aps_operation_report (work_order_id, id);

CREATE TABLE aps_order_action (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    revision BIGINT NOT NULL,
    prior_state VARCHAR(20) NOT NULL,
    next_state VARCHAR(20) NOT NULL,
    username VARCHAR(64) NOT NULL,
    reason VARCHAR(200) NOT NULL,
    modified_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_aps_order_action UNIQUE (order_id,revision),
    CONSTRAINT fk_aps_action_order FOREIGN KEY (order_id) REFERENCES aps_work_order(id)
);
