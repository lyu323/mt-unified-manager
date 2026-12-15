package com.lyu323.mtunified;

/** 四个来源项目的真实档案：仓库、许可证、能力、本 APK 落点与边界。 */
public final class Sources {
    public static final class S {
        public final String name, repo, license, stack, ability, landing, limit;
        S(String n,String r,String l,String s,String a,String d,String x){
            name=n;repo=r;license=l;stack=s;ability=a;landing=d;limit=x;
        }
        public String card(){
            return "【"+name+"】\n仓库："+repo+"\n许可："+license+"\n技术栈："+stack
                +"\n代表能力："+ability+"\n本 APK 落点："+landing+"\n边界："+limit
                +"\nhttps://github.com/"+repo+"\n";
        }
    }
    public static final S[] ALL = new S[]{
        new S("MP-Manager","AbdurazaaqMohammed/MP-Manager","GPL-3.0","Java / Android 6.0+",
            "双窗格拖放、书签历史、递归与按内容搜、Root/Shizuku 访问受限目录；APK 签名(JKS/PKCS12/PK8-PEM)、smali 反编译回编译、合并 split APK、ARSC 翻译模式、Dex Editor Pro、Sora Editor、Hex、文件对比、FTP 服务端/客户端、插件 SDK",
            "双栏文件页、APK 分析页、归档与编辑器、搜索、权限中心的 Root/Shizuku 通道、项目档案",
            "作者自述部分 APK 工具与插件行为未充分测试；插件以独立进程运行且权限隔离"),
        new S("Strata","CluvexStudio/Strata","AGPL-3.0","Kotlin / Jetpack Compose",
            "双栏拖放、回收站、按内容搜、批量重命名、分割合并、文件加密与加密保险库；ZIP/7z/RAR/TAR/GZ/XZ/ZST 归档带密码创建；APK/DEX 编辑、代码与 Hex 编辑器、apk-signer、FTP/SMB/SFTP/WebDAV",
            "双栏文件页、回收站开关、ZIP 归档页、文本与 Hex 编辑器、权限中心的网络与存储说明",
            "v1.0.0 早期版本；7z/RAR/加密保险库与网络协议需原生库，本 APK 未内置"),
        new S("FreeFileManager","cubewhy/FreeFileManager","GPL-3.0","Kotlin / Jetpack Compose",
            "中文界面；双栏、免费十六进制编辑器、文件编辑器、压缩解压、Root/Shizuku、图片查看器、音频播放器、APK 查看器/安装器与高级安装选项、挂载外部存储、分享菜单定位",
            "全中文 UI、Hex 编辑器、文本编辑器、APK 查看与提取、分享入口定位文件",
            "仍属早期阶段；内建反编译、APK 签名、FTP/SMB/WebDAV 在路线图上"),
        new S("OpenManager","uamo11/OpenManager","GPL-3.0","Java / Android",
            "自称 MT Manager alternative 的双栏逆向套件：DEX/Smali 与 HEX 编辑器、Apktool、AntiSplit、ARSC/AXML 编辑器、Shizuku & Root、Magisk/KernelSU 相关能力",
            "APK 分析页的 AXML 字符串池与权限清单解析、签名块识别、DEX/so 统计、权限中心的 Shizuku 引导",
            "更新极活跃；Apktool/smali 回编译与 ARSC 编辑需外部引擎，本 APK 只做只读分析")
    };
    private Sources(){}
}
