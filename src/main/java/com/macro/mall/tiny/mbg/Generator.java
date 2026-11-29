package com.macro.mall.tiny.mbg;

import org.mybatis.generator.api.MyBatisGenerator;
import org.mybatis.generator.config.Configuration;
import org.mybatis.generator.config.xml.ConfigurationParser;
import org.mybatis.generator.internal.DefaultShellCallback;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * MyBatis Generator 启动类。新增表后：
 * 1) 在 generatorConfig.xml 增加 table 配置；
 * 2) 保证工程当前能编译通过（不要提前写引用新实体的 Controller）；
 * 3) 从模块根目录运行本类，生成 model / mapper 接口 / mapper XML。
 * targetProject 是相对运行工作目录的路径，不要写成带模块名前缀的路径。
 */
public class Generator {
  public static void main(String[] args) throws Exception {
    // MBG 执行过程中的警告信息
    List<String> warnings = new ArrayList<String>();
    // 当生成的代码重复时，覆盖原代码
    boolean overwrite = true;
    // 读取 MBG 配置文件
    InputStream is = Generator.class.getResourceAsStream("/generatorConfig.xml");
    // 创建 MBG 配置解析器
    ConfigurationParser cp = new ConfigurationParser(warnings);
    // 解析配置文件
    Configuration config = cp.parseConfiguration(is);
    is.close();

    DefaultShellCallback callback = new DefaultShellCallback(overwrite);
    // 创建 MBG
    MyBatisGenerator myBatisGenerator = new MyBatisGenerator(config, callback, warnings);
    // 执行 MBG
    myBatisGenerator.generate(null);
    // 输出警告信息
    for (String warning : warnings) {
      System.out.println(warning);
    }
  }
}
