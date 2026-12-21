package com.campuslostfound.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Notification {
    private Long id;
    private Long userId;
    private String type;
    private String title;
    private String content;
    private String relatedType;
    private Long relatedId;
    private Integer isRead;
    private LocalDateTime createdAt;

    public String getTypeLabel() {
        if (type == null) {
            return "系统通知";
        }
        return switch (type) {
            case "CLAIM_SUBMITTED" -> "认领申请";
            case "CLAIM_APPROVED" -> "认领通过";
            case "CLAIM_REJECTED" -> "认领驳回";
            case "CLAIM_CANCELLED" -> "认领撤销";
            case "HANDOVER_COMPLETED" -> "交接完成";
            case "POST_APPROVED" -> "信息审核";
            case "POST_REJECTED" -> "审核驳回";
            case "POST_OFF_SHELF" -> "违规下架";
            case "POST_CLOSED" -> "信息关闭";
            default -> "系统通知";
        };
    }
}
