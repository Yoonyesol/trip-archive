package com.triparchive.trip_archive.mapper;

import com.triparchive.trip_archive.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface UserMapper {
    User findByUsername(@Param("username") String username);

    User findByNickname(@Param("nickname") String nickname);

    void updateNickname(@Param("username") String username, @Param("nickname") String nickname);

    void updateIntro(@Param("username") String username,@Param("intro")String intro);

    void updatePassword(@Param("username") String username,@Param("password")String password);
    void updateProfileImage(@Param("username") String username,@Param("url") String url);
    void save(User user);
}
