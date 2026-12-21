package com.campuslostfound.dto;

import com.campuslostfound.enums.PostType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PostRequest {

    @NotNull(message = "请选择信息类型")
    private PostType postType;

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过 100 个字符")
    private String title;

    @NotBlank(message = "物品描述不能为空")
    @Size(max = 3000, message = "物品描述不能超过 3000 个字符")
    private String description;

    @NotNull(message = "请选择物品分类")
    private Long categoryId;

    @NotNull(message = "请选择校园地点")
    private Long locationId;

    @Size(max = 100, message = "详细位置不能超过 100 个字符")
    private String placeDetail;

    @NotNull(message = "请选择丢失或拾获时间")
    private LocalDateTime eventTime;

    @Size(max = 5, message = "最多上传 5 张图片")
    private List<@Pattern(regexp = "^(/uploads/images/[A-Za-z0-9._-]+|/seed/[A-Za-z0-9._-]+|https?://[^\\s]+)$",
            message = "图片地址格式不合法") String> imageUrls;
}
