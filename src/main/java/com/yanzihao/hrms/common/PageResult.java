package com.yanzihao.hrms.common;

import java.util.List;

public record PageResult<T>(List<T> records, long total, int page, int size) {
}
