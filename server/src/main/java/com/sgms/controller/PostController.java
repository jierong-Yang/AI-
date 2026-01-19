package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.pojo.Post;
import com.sgms.service.PostService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/post")
@Validated
public class PostController {

    @Autowired
    private PostService postService;

    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       String type,
                       Long replyTo) {
        return postService.page(page, pageSize, type, replyTo);
    }

    @com.sgms.annotation.Log(operation = "发布帖子")
    @PostMapping
    public Result add(@Valid @RequestBody Post post) {
        return postService.add(post);
    }
    
    @com.sgms.annotation.Log(operation = "回复帖子")
    @PostMapping("/reply")
    public Result reply(@RequestBody Post post) {
        return postService.reply(post);
    }

    @com.sgms.annotation.Log(operation = "删除帖子")
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        return postService.delete(id);
    }
}
