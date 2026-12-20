package org.example.springbootweb.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.example.springbootweb.mapper.UserMapper;
import org.example.springbootweb.model.entity.User;
import org.example.springbootweb.service.UserService;
import org.springframework.stereotype.Service;


@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>  implements UserService{

}
