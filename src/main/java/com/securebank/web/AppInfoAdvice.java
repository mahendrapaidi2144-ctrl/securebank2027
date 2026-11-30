package com.securebank.web;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.net.InetAddress;

/**
 * Adds environment, version and host name to every UI page.
 * DevOps teaching aid:
 *  - env      : shows DEV vs PROD (set APP_ENV) so students see which stage they hit
 *  - version  : changes after each pipeline run (proves the new build is live)
 *  - hostName : EC2 instance / Kubernetes pod name - refresh to watch the load balancer switch hosts
 */
@ControllerAdvice(assignableTypes = WebController.class)
public class AppInfoAdvice {

    private final String appEnv;
    private final String appVersion;
    private final String buildTime;
    private final String hostName;

    public AppInfoAdvice(@Value("${app.env}") String appEnv,
                         @Value("${app.build-tag:}") String buildTag,
                         ObjectProvider<BuildProperties> buildProperties) {
        this.appEnv = appEnv.toUpperCase();
        BuildProperties build = buildProperties.getIfAvailable();
        String version = build != null ? build.getVersion() : "dev";
        // build-tag = short commit id passed in by CodeBuild / Kubernetes (optional)
        this.appVersion = buildTag.isBlank() ? version : version + " (" + buildTag + ")";
        this.buildTime = build != null && build.getTime() != null ? build.getTime().toString() : "-";
        this.hostName = resolveHostName();
    }

    @ModelAttribute("appEnv")
    public String appEnv() { return appEnv; }

    @ModelAttribute("appVersion")
    public String appVersion() { return appVersion; }

    @ModelAttribute("buildTime")
    public String buildTime() { return buildTime; }

    @ModelAttribute("hostName")
    public String hostName() { return hostName; }

    private static String resolveHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
