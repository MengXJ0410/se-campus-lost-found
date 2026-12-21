package com.campuslostfound.dto;

import lombok.Data;

@Data
public class HotLocationView {
    private Long id;
    private String name;
    private String area;
    private Long postCount;
}
