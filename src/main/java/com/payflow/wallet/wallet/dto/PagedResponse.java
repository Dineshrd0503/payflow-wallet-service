package com.payflow.wallet.wallet.dto;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Stable pagination wrapper avoiding Spring Data's raw PageImpl JSON serialization warnings.
 */
public record PagedResponse<T>(List<T> items,int page,int size,long totalItems,int totalPages,boolean last) {
    /** Maps a Spring Data Page into a PagedResponse DTO. */
    public static <T> PagedResponse<T> from(Page<T> pageData){
        return new PagedResponse<>(pageData.getContent(), pageData.getNumber(), pageData.getSize(), 
        pageData.getTotalElements(), pageData.getTotalPages(), pageData.isLast());
    }

}
