package com.example.voucher.module.push.infrastructure.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.Map;

@Mapper
public interface PushTaskMapper {

    void insert(Map<String, Object> row);
}
