package com.ajeng.uts_loan.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Amplop seragam untuk seluruh respons API, sukses maupun galat.
 *
 * <p>Field yang tidak terisi dibuang dari JSON, jadi respons sukses tidak lagi
 * membawa "errors": null dan respons galat tidak membawa "data": null.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebResponse<T> {

    @Builder.Default
    private Boolean success = Boolean.TRUE;

    private String message;

    private T data;

    private String errors;

    private PagingResponse paging;

    public static <T> WebResponse<T> ok(String message, T data) {
        return WebResponse.<T>builder().success(true).message(message).data(data).build();
    }

    public static <T> WebResponse<T> ok(String message, T data, PagingResponse paging) {
        return WebResponse.<T>builder().success(true).message(message).data(data).paging(paging).build();
    }

    public static WebResponse<String> error(String message) {
        return WebResponse.<String>builder().success(false).errors(message).build();
    }
}
