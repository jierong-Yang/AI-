package com.sgms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.PostMapper;
import com.sgms.pojo.Post;
import com.sgms.service.PostService;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements PostService {

    @Override
    public Result page(Integer page, Integer pageSize, String type, Long replyTo) {
        PageHelper.startPage(page, pageSize);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        
        if (replyTo != null) {
            wrapper.eq(Post::getReplyTo, replyTo);
        } else {
            if (type != null && !type.isEmpty()) {
                wrapper.eq(Post::getType, type);
            }
            wrapper.and(w -> w.isNull(Post::getReplyTo).or().eq(Post::getReplyTo, 0L));
        }
        
        wrapper.orderByDesc(Post::getCreateTime);
        
        List<Post> list = list(wrapper);
        PageInfo<Post> pageInfo = new PageInfo<>(list);
        return Result.success(pageInfo);
    }

    @Override
    public Result add(Post post) {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null) {
            post.setAuthorName((String) claims.get("name"));
            post.setAuthorRole((String) claims.get("role"));
        }
        post.setCreateTime(LocalDateTime.now());
        post.setUpdateTime(LocalDateTime.now());
        
        // Permission check
        if ("ANNOUNCEMENT".equals(post.getType())) {
            String role = (String) claims.get("role");
            if (!RoleEnum.ADMIN.name().equals(role) && !RoleEnum.TEACHER.name().equals(role)) {
                return Result.error("只有管理员和教师可以发布公告");
            }
        }
        
        save(post);
        return Result.success();
    }

    @Override
    public Result delete(Long id) {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        String name = (String) claims.get("name");
        
        Post post = getById(id);
        if (post == null) return Result.error("帖子不存在");
        
        if (RoleEnum.ADMIN.name().equals(role) || name.equals(post.getAuthorName())) {
            removeById(id);
            // Also remove replies?
            LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Post::getReplyTo, id);
            remove(wrapper);
            return Result.success();
        }
        
        return Result.error("无权删除");
    }
    
    @Override
    public Result reply(Post post) {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null) {
            post.setAuthorName((String) claims.get("name"));
            post.setAuthorRole((String) claims.get("role"));
        }
        post.setCreateTime(LocalDateTime.now());
        post.setUpdateTime(LocalDateTime.now());
        save(post);
        return Result.success();
    }
}
