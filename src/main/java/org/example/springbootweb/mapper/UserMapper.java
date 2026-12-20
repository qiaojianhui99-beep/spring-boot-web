package org.example.springbootweb.mapper;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.springbootweb.model.entity.User;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}