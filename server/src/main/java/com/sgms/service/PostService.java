package com.sgms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sgms.common.Result;
import com.sgms.pojo.Post;

public interface PostService extends IService<Post> {
    Result page(Integer page, Integer pageSize, String type, Long replyTo);
    Result add(Post post);
    Result delete(Long id);
    Result reply(Post post);
}
