package com.expert.dto;

import lombok.Data;

@Data
public class UserUpdateRequest {

    private String realName;
    private String email;
    private String phone;
    private String avatar;
    private String role;
    private Integer status;
}
