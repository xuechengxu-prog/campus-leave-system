package com.example.campusleave.dto.response;

import lombok.Data;

import java.util.List;

@Data
public class PageResponseDTO<T> {
    private Long total;
    private Integer pageNum;
    private Integer pageSize;
    private List<T> list;

    public static <T> PageResponseDTO<T> of(Long total, Integer pageNum, Integer pageSize, List<T> list) {
        PageResponseDTO<T> page = new PageResponseDTO<>();
        page.setTotal(total);
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setList(list);
        return page;
    }
}
