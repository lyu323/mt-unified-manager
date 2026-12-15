package com.lyu323.mtunified;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** 只读 APK 分析：ZIP 清单、签名块方案、二进制 AXML 字符串池、dex/so/权限统计。 */
public final class ApkInfo {
    public static final class Result {
        public String name="", pkg="?", version="?"; public List<String> perms=new ArrayList<String>();
        public int dex, so, entries, minSdk=-1, targetSdk=-1;
        public boolean v1, v2, v3, v31, stamp;
        public long size;
        public String text="";
        public List<String> libs=new ArrayList<String>();
    }

    public static Result read(File f){
        Result r=new Result(); r.name=f.getName(); r.size=f.length();
        StringBuilder b=new StringBuilder();
        try{
            ZipFile z=new ZipFile(f);
            Enumeration<? extends ZipEntry> en=z.entries();
            while(en.hasMoreElements()){
                ZipEntry e=en.nextElement(); r.entries++;
                String n=e.getName();
                if(n.endsWith(".dex")) r.dex++;
                if(n.endsWith(".so")){
                    r.so++; String[] p=n.split("/");
                    if(p.length>=2) r.libs.add(p[p.length-2]);
                }
                if(n.startsWith("META-INF/") && (n.endsWith(".RSA")||n.endsWith(".SF")||n.endsWith(".DSA"))) r.v1=true;
            }
            // 签名块：EOCD 之前找 magic，反推 size 与 ID-value pairs
            byte[] all=readAll(f);
            int magic=lastIndexOf(all,"APK Sig Block 42");
            if(magic>0 && magic>=8){
                long sz=le64(all,magic-8);
                int start=(int)(magic-sz+8); // 跳过第一个 size 字段(8字节)
                int end=magic-8;
                int q=start;
                while(q+12<=end){
                    long len=le64(all,q); int id=(int)le32(all,q+8);
                    if(len<8||len>end-q) break;
                    if(id==0x7109871a) r.v2=true;
                    else if(id==0xf05368c0) r.v3=true;
                    else if(id==0x1b93ad61) r.v31=true;
                    else if(id==0x504b4453) r.stamp=true;
                    q+= (int)(8+len);
                }
            }
            ZipEntry ax=z.getEntry("AndroidManifest.xml");
            if(ax!=null){
                ByteArrayOutputStream o=new ByteArrayOutputStream();
                InputStream in=z.getInputStream(ax); byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))>0) o.write(buf,0,n);
                in.close();
                parseAxml(o.toByteArray(),r);
            }
            z.close();
            b.append("文件：").append(r.name).append('\n')
             .append("大小：").append(fmt(r.size)).append("　条目：").append(r.entries).append('\n')
             .append("包名（推测）：").append(r.pkg).append("　版本：").append(r.version).append('\n')
             .append("签名：v1=").append(yn(r.v1)).append("　v2=").append(yn(r.v2))
             .append("　v3=").append(yn(r.v3)).append("　v3.1=").append(yn(r.v31))
             .append("　源戳=").append(yn(r.stamp)).append('\n')
             .append("dex：").append(r.dex).append(" 个　native so：").append(r.so).append(" 个\n")
             .append("架构：").append(join(r.libs)).append('\n')
             .append("SDK（字符串池推测）：min=").append(r.minSdk).append(" target=").append(r.targetSdk).append('\n')
             .append("清单权限（").append(r.perms.size()).append("）：\n");
            for(String p:r.perms) b.append("  · ").append(p).append('\n');
            b.append("\n注：AXML 为二进制 XML，本页通过字符串池只读提取，不回编译、不修改原包。");
        }catch(Exception e){ b.append("解析失败：").append(e.getClass().getSimpleName()).append(' ').append(e.getMessage()); }
        r.text=b.toString(); return r;
    }

    /** 解析 binary XML 的 ResStringPool，筛出权限、包名、版本号与 uses-sdk 数值。 */
    private static void parseAxml(byte[] d,Result r){
        try{
            if(d.length<16||le16(d,0)!=0x0003||le16(d,2)!=0x0008) return;
            int spOff=le32(d,8), spCount=le32(d,spOff+8), strOff=le32(d,spOff+20);
            int flags=le32(d,spOff+16); boolean utf8=(flags&0x100)!=0;
            List<String> ss=new ArrayList<String>();
            for(int i=0;i<spCount&&i<20000;i++){
                int o=spOff+strOff+le32(d,spOff+24+i*4);
                if(o<0||o>=d.length) continue;
                String s;
                if(utf8){
                    // 前缀：UTF-16 字符数 varint + UTF-8 字节数 varint，之后才是内容
                    int[] a=len8(d,o); int[] c=len8(d,a[1]);
                    int p=c[1], n=c[0];
                    if(n<0||p+n>d.length) continue;
                    s=new String(d,p,n,StandardCharsets.UTF_8);
                }else{
                    int len=le16(d,o); o+=2;
                    if(len<0||o+len*2>d.length) continue;
                    s=new String(d,o,len*2,StandardCharsets.UTF_16LE);
                }
                ss.add(s);
            }
            TreeSet<String> perms=new TreeSet<String>();
            for(String s:ss){
                if(s.startsWith("android.permission.")||s.startsWith("com.android.")&&s.contains("permission")) perms.add(s);
                if(r.pkg.equals("?") && s.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*){2,}")) r.pkg=s;
                if(s.matches("\\d+\\.\\d+(\\.\\d+)?")) r.version=s;
                if(s.length()<40&&s.matches("[0-9]+")){
                    int v=Integer.parseInt(s);
                    if(v>=14&&v<=40){ if(r.minSdk<0) r.minSdk=v; else r.targetSdk=Math.max(r.targetSdk,v); }
                }
            }
            r.perms=new ArrayList<String>(perms);
        }catch(Exception ignored){}
    }
    private static String yn(boolean b){ return b?"是":"否"; }
    private static String fmt(long n){
        if(n<1024) return n+" B";
        if(n<1048576) return String.format(Locale.CHINA,"%.1f KB",n/1024.0);
        return String.format(Locale.CHINA,"%.1f MB",n/1048576.0);
    }
    private static String join(List<String> l){
        TreeSet<String> t=new TreeSet<String>(l); StringBuilder b=new StringBuilder();
        for(String s:t){ if(b.length()>0) b.append(", "); b.append(s); }
        return b.length()==0?"无":b.toString();
    }
    private static byte[] readAll(File f) throws IOException {
        long n=f.length(); if(n>160*1024*1024) return new byte[0];
        byte[] d=new byte[(int)n]; InputStream in=new FileInputStream(f);
        int g=0; while(g<d.length){ int k=in.read(d,g,d.length-g); if(k<0) break; g+=k; }
        in.close(); return g==d.length?d:Arrays.copyOf(d,g);
    }
    private static int lastIndexOf(byte[] d,String s){
        byte[] p=s.getBytes(StandardCharsets.US_ASCII);
        for(int i=d.length-p.length;i>=0;i--){
            boolean ok=true; for(int j=0;j<p.length;j++) if(d[i+j]!=p[j]){ok=false;break;}
            if(ok) return i;
        }
        return -1;
    }
    /** ResStringPool 的 UTF-8 长度 varint：返回 {值, 下一个偏移}。 */
    private static int[] len8(byte[] d,int o){
        if(o>=d.length) return new int[]{0,o};
        int v=d[o]&0xff;
        if((v&0x80)!=0){ if(o+1>=d.length) return new int[]{0,o};
            return new int[]{((v&0x7f)<<8)|(d[o+1]&0xff),o+2}; }
        return new int[]{v,o+1};
    }
    private static int le16(byte[] d,int o){ return (d[o]&0xff)|((d[o+1]&0xff)<<8); }
    private static int le32(byte[] d,int o){ return (d[o]&0xff)|((d[o+1]&0xff)<<8)|((d[o+2]&0xff)<<16)|((d[o+3]&0xff)<<24); }
    private static long le64(byte[] d,int o){ return (le32(d,o)&0xffffffffL)|((long)le32(d,o+4)<<32); }
    private ApkInfo(){}
}
