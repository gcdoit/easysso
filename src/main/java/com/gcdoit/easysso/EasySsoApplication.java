package com.gcdoit.easysso;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * EasySSO 主启动类
 * 基于 OIDC 协议的企业级 SSO 统一用户认证中心
 *
 * @author EasySSO
 */
@SpringBootApplication
public class EasySsoApplication {

    public static void main(String[] args) {
        SpringApplication.run(EasySsoApplication.class, args);

        System.out.println("==================================================");
        System.out.println("                EasySSO 启动成功！                  ");
        System.out.println("==================================================");

    }

}
