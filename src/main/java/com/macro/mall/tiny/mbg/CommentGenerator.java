package com.macro.mall.tiny.mbg;

import org.mybatis.generator.api.IntrospectedColumn;
import org.mybatis.generator.api.IntrospectedTable;
import org.mybatis.generator.api.dom.java.FullyQualifiedJavaType;
import org.mybatis.generator.api.dom.java.TopLevelClass;
import org.mybatis.generator.internal.DefaultCommentGenerator;
import org.mybatis.generator.internal.util.StringUtility;
import org.mybatis.generator.api.dom.java.Field;

/**
 * 自定义注释生成器：
 * 1) 把数据库字段的 COMMENT 写成实体字段的 Javadoc；
 * 2) 给实体类引入 Schema 的 import，并在字段上生成 @Schema(description="...")，
 *    供 springdoc / OpenAPI 文档识别（等价于旧版 @ApiModelProperty）。
 * 由 generatorConfig.xml 的 commentGenerator type 指定，配合 addRemarkComments=true 使用。
 */
public class CommentGenerator extends DefaultCommentGenerator {
  private boolean addRemarkComments = false;
  private static final FullyQualifiedJavaType SCHEMA_TYPE =
      new FullyQualifiedJavaType("io.swagger.v3.oas.annotations.media.Schema");

  @Override
  public void addConfigurationProperties(java.util.Properties properties) {
    super.addConfigurationProperties(properties);
    this.addRemarkComments = StringUtility.isTrue(properties.getProperty("addRemarkComments"));
  }

  /** 给生成的实体类加上 @Schema 的 import，字段注解即可简写为 @Schema */
  @Override
  public void addModelClassComment(TopLevelClass topLevelClass, IntrospectedTable introspectedTable) {
    super.addModelClassComment(topLevelClass, introspectedTable);
    if (addRemarkComments) {
      topLevelClass.addImportedType(SCHEMA_TYPE);
    }
  }

  /** 字段：Javadoc + @Schema(description="数据库备注") */
  @Override
  public void addFieldComment(Field field, IntrospectedTable introspectedTable,
                              IntrospectedColumn introspectedColumn) {
    String remarks = introspectedColumn.getRemarks();
    if (addRemarkComments && StringUtility.stringHasValue(remarks)) {
      addFieldJavaDoc(field, remarks);
      field.addAnnotation("@Schema(description = \"" + escapeJavaString(remarks) + "\")");
    }
  }

  private void addFieldJavaDoc(Field field, String remarks) {
    field.addJavaDocLine("/**");
    String[] remarkLines = remarks.split(System.lineSeparator());
    for (String remarkLine : remarkLines) {
      field.addJavaDocLine(" * " + remarkLine);
    }
    field.addJavaDocLine(" */");
  }

  /** 转义备注中的引号和反斜杠，避免生成的 Java 字符串语法错误 */
  private String escapeJavaString(String value) {
    return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", " ");
  }
}
