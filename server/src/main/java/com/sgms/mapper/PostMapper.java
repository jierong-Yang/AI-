package com.sgms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgms.pojo.Post;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PostMapper extends BaseMapper<Post> {
}
