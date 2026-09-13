package com.ajeng.uts_loan.dto;

import org.springframework.data.domain.Page;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PagingResponse {

    private Integer currentPage;

    private Integer totalPage;

    private Integer size;

    /** Jumlah seluruh baris yang cocok, bukan hanya yang ada di halaman ini. */
    private Long totalItems;

    public static PagingResponse from(Page<?> page) {
        return PagingResponse.builder()
                .currentPage(page.getNumber())
                .totalPage(page.getTotalPages())
                .size(page.getSize())
                .totalItems(page.getTotalElements())
                .build();
    }
}
