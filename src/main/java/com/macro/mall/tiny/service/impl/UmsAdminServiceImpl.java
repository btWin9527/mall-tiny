package com.macro.mall.tiny.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.macro.mall.tiny.common.utils.JwtTokenUtil;
import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.domain.UmsResource;
import com.macro.mall.tiny.service.UmsAdminService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 后台用户服务实现：当前用内存中的演示用户，不依赖 ums_admin 表。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UmsAdminServiceImpl implements UmsAdminService {
  /** 存放默认用户信息 */
  private List<AdminUserDetails> adminUserDetailsList = new ArrayList<>();
  /** 存放默认资源信息 */
  private List<UmsResource> resourceList = new ArrayList<>();

  private final JwtTokenUtil jwtTokenUtil;
  private final PasswordEncoder passwordEncoder;

  @PostConstruct
  private void init() {
    adminUserDetailsList.add(AdminUserDetails.builder()
            .username("admin")
            .password(passwordEncoder.encode("123456"))
            .authorityList(CollUtil.toList(
                    "pms:brand:create", "pms:brand:update", "pms:brand:delete",
                    "pms:brand:list", "pms:brand:listAll"))
            .build());
    adminUserDetailsList.add(AdminUserDetails.builder()
            .username("macro")
            .password(passwordEncoder.encode("123456"))
            .authorityList(CollUtil.toList("pms:brand:listAll"))
            .build());

    resourceList.add(UmsResource.builder()
            .id(1L)
            .name("pms:brand:create")
            .url("/brand/create")
            .build());
    resourceList.add(UmsResource.builder()
            .id(2L)
            .name("pms:brand:update")
            .url("/brand/update/**")
            .build());
    resourceList.add(UmsResource.builder()
            .id(3L)
            .name("pms:brand:delete")
            .url("/brand/delete/**")
            .build());
    resourceList.add(UmsResource.builder()
            .id(4L)
            .name("pms:brand:list")
            .url("/brand/list")
            .build());
    resourceList.add(UmsResource.builder()
            .id(5L)
            .name("pms:brand:listAll")
            .url("/brand/listAll")
            .build());
  }

  @Override
  public AdminUserDetails getAdminByUsername(String username) {
    List<AdminUserDetails> findList = adminUserDetailsList.stream()
            .filter(item -> item.getUsername().equals(username))
            .collect(Collectors.toList());
    if (CollUtil.isNotEmpty(findList)) {
      return findList.get(0);
    }
    return null;
  }

  @Override
  public List<UmsResource> getResourceList() {
    return resourceList;
  }

  @Override
  public String login(String username, String password) {
    String token = null;
    try {
      UserDetails userDetails = getAdminByUsername(username);
      if (userDetails == null) {
        return token;
      }
      if (!passwordEncoder.matches(password, userDetails.getPassword())) {
        throw new BadCredentialsException("密码不正确");
      }
      SecurityContextHolder.getContext().setAuthentication(
              new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
      token = jwtTokenUtil.generateToken(userDetails);
    } catch (AuthenticationException e) {
      log.warn("登录异常:{}", e.getMessage());
    }
    return token;
  }
}
