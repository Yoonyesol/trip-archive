package com.triparchive.trip_archive.entity;

import lombok.Data;

@Data
public class User {
    private Integer id;
    private String username;
    private String password;
    private String nickname;
    private String intro;
    private String url;
    private String createdAt;
}
