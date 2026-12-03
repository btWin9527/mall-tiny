package com.macro.mall.tiny.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.macro.mall.tiny.common.utils.JwtTokenUtil;
import com.macro.mall.tiny.common.utils.OtpSecretCipher;
import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.domain.UmsResource;
import com.macro.mall.tiny.mbg.mapper.UmsAdminMapper;
import com.macro.mall.tiny.mbg.model.UmsAdmin;
import com.macro.mall.tiny.mbg.model.UmsAdminExample;
import com.macro.mall.tiny.service.UmsAdminService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 后台用户服务实现：用户数据来自 ums_admin 表，资源列表暂用内存演示数据。
 */
@Service
@RequiredArgsConstructor
public class UmsAdminServiceImpl implements UmsAdminService {
  private final UmsAdminMapper adminMapper;
  private final JwtTokenUtil jwtTokenUtil;
  private final PasswordEncoder passwordEncoder;
  private final OtpSecretCipher otpSecretCipher;

  /** 存放默认资源信息 */
  private final List<UmsResource> resourceList = new ArrayList<>();

  @PostConstruct
  private void init() {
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
    UmsAdmin admin = findAdmin(username);
    return admin == null ? null : toUserDetails(admin);
  }

  @Override
  public List<UmsResource> getResourceList() {
    return resourceList;
  }

  @Override
  public String login(String username, String password) {
    UserDetails userDetails = getAdminByUsername(username);
    if (userDetails == null || !passwordEncoder.matches(password, userDetails.getPassword())) {
      return null;
    }
    return generateToken(username);
  }

  @Override
  public boolean checkPassword(String username, String rawPassword) {
    if (rawPassword == null || rawPassword.isEmpty()) {
      return false;
    }
    UserDetails userDetails = getAdminByUsername(username);
    return userDetails != null && passwordEncoder.matches(rawPassword, userDetails.getPassword());
  }

  @Override
  public String generateToken(String username) {
    UmsAdmin admin = findAdmin(username);
    if (admin == null) {
      return null;
    }
    UserDetails userDetails = toUserDetails(admin);
    SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
    // 记录本次登录时间
    UmsAdmin loginUpdate = new UmsAdmin();
    loginUpdate.setId(admin.getId());
    loginUpdate.setLoginTime(new Date());
    adminMapper.updateByPrimaryKeySelective(loginUpdate);
    return jwtTokenUtil.generateToken(userDetails);
  }

  @Override
  public String getOtpSecret(String username) {
    UmsAdmin admin = findAdmin(username);
    return admin == null ? null : otpSecretCipher.decrypt(admin.getOtpSecret());
  }

  @Override
  public void updateOtpSecret(String username, String secret) {
    UmsAdmin admin = findAdmin(username);
    if (admin == null) {
      return;
    }
    UmsAdmin update = new UmsAdmin();
    update.setId(admin.getId());
    update.setOtpSecret(otpSecretCipher.encrypt(secret));
    adminMapper.updateByPrimaryKeySelective(update);
  }

  @Override
  public void clearOtpSecret(String username) {
    UmsAdmin admin = findAdmin(username);
    if (admin == null) {
      return;
    }
    // 非选择性更新才能把字段写成 null
    admin.setOtpSecret(null);
    adminMapper.updateByPrimaryKey(admin);
  }

  /** 按用户名查库，status=0 的账号视为不可用 */
  private UmsAdmin findAdmin(String username) {
    if (username == null || username.isEmpty()) {
      return null;
    }
    UmsAdminExample example = new UmsAdminExample();
    example.createCriteria().andUsernameEqualTo(username);
    List<UmsAdmin> list = adminMapper.selectByExample(example);
    if (CollUtil.isEmpty(list)) {
      return null;
    }
    UmsAdmin admin = list.get(0);
    if (!Integer.valueOf(1).equals(admin.getStatus())) {
      return null;
    }
    return admin;
  }

  /** 数据库实体转成 Spring Security 用户主体 */
  private AdminUserDetails toUserDetails(UmsAdmin admin) {
    return AdminUserDetails.builder()
            .username(admin.getUsername())
            .password(admin.getPassword())
            .authorityList(getAuthorityList(admin.getUsername()))
            .build();
  }

  /** 权限标识暂按用户名映射，后续改为查 ums_role / ums_resource 关联表 */
  private List<String> getAuthorityList(String username) {
    if ("admin".equals(username)) {
      return CollUtil.toList(
              "pms:brand:create", "pms:brand:update", "pms:brand:delete",
              "pms:brand:list", "pms:brand:listAll");
    }
    if ("macro".equals(username)) {
      return CollUtil.toList("pms:brand:listAll");
    }
    return CollUtil.toList();
  }
}
