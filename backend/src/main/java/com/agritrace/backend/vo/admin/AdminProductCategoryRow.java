package com.agritrace.backend.vo.admin;

public record AdminProductCategoryRow(Long id, String categoryName, int sortOrder,
                                      int status, long productCount) {}
