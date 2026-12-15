package com.lyu323.mtunified;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** MT 统一管理器：四项目能力整合 + 统一权限中心。纯 Java 动态 UI，零第三方库。 */
public class MainActivity extends Activity {
    private LinearLayout content, tabbar;
    private TextView status;
    private int page = 0, theme = 0;
    private SharedPreferences pref;
    private static final String[] TABS = {"双栏文件","APK 分析","源码库","归档","编辑器","权限中心","项目档案","设置"};

    // 双栏状态
    private final Pane L = new Pane("左"), R = new Pane("右");
    private class Pane { String tag; File path; File sel; LinearLayout box; TextView pathTv;
        Pane(String t){tag=t;} }
    private TextView tvApk, tvZip, tvEd, tvPerm;
    private EditText etEd, etPath;
    private SourceAssets.Pack curPack = null;

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        try { buildUi(); }
        catch (Throwable t) { showFatal(t); }
    }
    private void showFatal(Throwable t){
        try{
            LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL);
            v.setBackgroundColor(0xFF0D1522); v.setPadding(dp(20),dp(40),dp(20),dp(20));
            TextView a=new TextView(this); a.setText("MT 统一管理器");
            a.setTextColor(0xFFFFFFFF); a.setTextSize(20); v.addView(a);
            TextView b=new TextView(this);
            b.setText("界面初始化异常，已安全兜底（不会闪退）。\n\n"
                + "错误："+t.getClass().getSimpleName()+" "+String.valueOf(t.getMessage())+"\n\n"
                + "可尝试：到「设置 → 应用管理 → MT统一管理器」开启「管理所有文件」，"
                + "或清除应用数据后重新打开。");
            b.setTextColor(0xFFDCE6F2); b.setTextSize(13); b.setPadding(0,dp(16),0,0); v.addView(b);
            Button c=new Button(this); c.setText("打开系统应用设置");
            c.setOnClickListener(new View.OnClickListener(){public void onClick(View x){
                try{ startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:"+getPackageName()))); }catch(Exception ignored){}
            }}); v.addView(c);
            setContentView(v);
        }catch(Throwable ignored){}
    }
    private void buildUi(){
        pref=getSharedPreferences("mtu",MODE_PRIVATE);
        theme=pref.getInt("theme",0);
        try {
            L.path=Environment.getExternalStorageDirectory();
            R.path=new File(Environment.getExternalStorageDirectory(),"Download");
            if(!R.path.exists()) R.path=L.path;
        } catch(Throwable t){
            L.path=getFilesDir(); R.path=getFilesDir();
        }
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg());

        TextView title=new TextView(this); title.setText("MT 统一管理器");
        title.setTextColor(txt()); title.setTextSize(21); title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(16),dp(18),dp(16),dp(2)); root.addView(title);
        TextView sub=new TextView(this); sub.setText("四项目能力整合 · 统一权限中心 · 全中文");
        sub.setTextColor(0xFF7FA8DC); sub.setTextSize(12); sub.setPadding(dp(16),0,dp(16),dp(10)); root.addView(sub);
        status=new TextView(this); status.setTextColor(0xFF9FD8B0); status.setTextSize(11);
        status.setPadding(dp(16),0,dp(16),dp(8)); root.addView(status);

        tabbar=new LinearLayout(this); tabbar.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView hs=new HorizontalScrollView(this); hs.addView(tabbar);
        hs.setHorizontalScrollBarEnabled(false); root.addView(hs);
        for(int i=0;i<TABS.length;i++){
            final int k=i;
            Button b2=new Button(this); b2.setText(TABS[i]); b2.setTextSize(11);
            b2.setBackgroundColor(i==page?0xFF2F6FE0:0x223A557F); b2.setTextColor(0xFFFFFFFF);
            b2.setPadding(dp(10),dp(4),dp(10),dp(4));
            b2.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ page=k; showPage(); }});
            tabbar.addView(b2);
        }
        ScrollView sc=new ScrollView(this); sc.setFillViewport(true);
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12),dp(10),dp(12),dp(30)); sc.addView(content);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1f));
        setContentView(root);
        showPage();
    }
    private void showPage(){
        content.removeAllViews();
        for(int i=0;i<tabbar.getChildCount();i++)
            tabbar.getChildAt(i).setBackgroundColor(i==page?0xFF2F6FE0:0x223A557F);
        try { status.setText(PermCenter.summary(this)+"　|　"+TABS[page]); }
        catch(Throwable t){ status.setText("权限状态读取受限　|　"+TABS[page]); }
        try { renderPage(); }
        catch(Throwable t){
            try{
                content.removeAllViews();
                cardTitle("页面加载被拦截");
                cardText("错误："+t.getClass().getSimpleName()+" "+String.valueOf(t.getMessage())
                    +"\n\n多半是「所有文件访问」未授权或该目录不可读。请到「权限中心」开启后重试；"
                    + "本版本已做兜底，不会闪退。");
                content.addView(button("去权限中心",new View.OnClickListener(){public void onClick(View v){
                    page=5; showPage(); }}));
            }catch(Throwable ignored){}
        }
    }
    private void renderPage(){
        switch(page){
            case 0: pageFiles(); break;
            case 1: pageApk(); break;
            case 2: pageSourceLib(); break;
            case 3: pageZip(); break;
            case 4: pageEditor(); break;
            case 5: pagePerm(); break;
            case 6: pageSources(); break;
            default: pageSettings(); break;
        }
    }

    // ---------------- 0 双栏文件 ----------------
    private void pageFiles(){
        if(!PermCenter.check(this).get(0).granted){
            TextView w=cardText("⚠ 未授权「所有文件访问」，双栏可能读不到目录。点下方按钮去开启；"
                + "本版本已对无权限场景做兜底，不会闪退。");
            w.setTextColor(0xFFFFCC80);
            content.addView(button("去开启所有文件访问",new View.OnClickListener(){public void onClick(View v){
                try{ startActivity(PermCenter.intent(MainActivity.this,PermCenter.A_ALLFILES)); }
                catch(Exception e){ toast("请手动到系统设置开启"); }
            }}));
        }
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(paneView(L),new LinearLayout.LayoutParams(0,-2,1f));
        row.addView(paneView(R),new LinearLayout.LayoutParams(0,-2,1f));
        content.addView(row);
        cardTitle("栏间操作");
        LinearLayout g1=new LinearLayout(this); g1.setOrientation(LinearLayout.HORIZONTAL); content.addView(g1);
        g1.addView(smallBtn("复制 →",new View.OnClickListener(){public void onClick(View v){move(L,R,false);}}),lp());
        g1.addView(smallBtn("← 复制",new View.OnClickListener(){public void onClick(View v){move(R,L,false);}}),lp());
        LinearLayout g2=new LinearLayout(this); g2.setOrientation(LinearLayout.HORIZONTAL); content.addView(g2);
        g2.addView(smallBtn("移动 →",new View.OnClickListener(){public void onClick(View v){move(L,R,true);}}),lp());
        g2.addView(smallBtn("← 移动",new View.OnClickListener(){public void onClick(View v){move(R,L,true);}}),lp());
        LinearLayout g3=new LinearLayout(this); g3.setOrientation(LinearLayout.HORIZONTAL); content.addView(g3);
        g3.addView(smallBtn("同步两栏路径",new View.OnClickListener(){public void onClick(View v){
            R.path=L.path; refresh(R); toast("已同步"); }}),lp());
        g3.addView(smallBtn("显示/隐藏隐藏文件",new View.OnClickListener(){public void onClick(View v){
            boolean h=!pref.getBoolean("hidden",false); pref.edit().putBoolean("hidden",h).apply();
            refresh(L); refresh(R); toast(h?"显示隐藏文件":"隐藏隐藏文件"); }}),lp());
        etPath=input("跳转到路径（绝对路径）",L.path.getAbsolutePath(),InputType.TYPE_CLASS_TEXT);
        content.addView(button("跳转左栏路径",new View.OnClickListener(){public void onClick(View v){
            File f=new File(etPath.getText().toString().trim());
            if(!f.exists()||!f.isDirectory()){ toast("目录不存在或没权限"); return; }
            L.path=f; refresh(L);
        }}));
        cardText("点目录进入，点文件弹出菜单（复制/移动/重命名/删除/APK 分析/文本/Hex/解压）。\n"
            + "受限目录（Android/data、/data/data）需 Shizuku 或 Root，见「权限中心」。\n"
            + "删除默认进本应用私有回收站，可在「设置」清空。");
        refresh(L); refresh(R);
    }
    private View paneView(final Pane p){
        LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL);
        v.setBackgroundColor(theme==1?0xFFF0F3F8:0xFF16243A);
        v.setPadding(dp(6),dp(6),dp(6),dp(6));
        TextView t=new TextView(this); t.setTextColor(0xFF8FB4E8); t.setTextSize(11); p.pathTv=t; v.addView(t);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); p.box=box; v.addView(box);
        Button up=new Button(this); up.setText("↑ 上级"); up.setTextSize(10);
        up.setOnClickListener(new View.OnClickListener(){public void onClick(View x){
            File q=p.path.getParentFile(); if(q!=null&&q.exists()){p.path=q;refresh(p);} }});
        v.addView(up);
        return v;
    }
    private void refresh(final Pane p){
        if(p.pathTv==null) return;
        p.pathTv.setText(p.tag+"栏："+p.path.getAbsolutePath());
        p.box.removeAllViews();
        p.sel=null;
        File[] fs=null; String err=null;
        try { fs=p.path.listFiles(); }
        catch(SecurityException e){ err="权限不足："+e.getMessage(); }
        catch(Throwable e){ err=e.getClass().getSimpleName()+" "+String.valueOf(e.getMessage()); }
        if(fs==null){
            TextView x=new TextView(this);
            x.setText(err==null?"（目录不可读，检查权限中心）":("（无法读取："+err+"）\n去「权限中心」开启所有文件访问"));
            x.setTextColor(0xFFFF8888); x.setTextSize(11); x.setPadding(dp(4),dp(8),dp(4),dp(8));
            p.box.addView(x); return;
        }
        Arrays.sort(fs,new Comparator<File>(){public int compare(File a,File b){
            if(a.isDirectory()!=b.isDirectory()) return a.isDirectory()?-1:1;
            return a.getName().compareToIgnoreCase(b.getName()); }});
        boolean hidden=pref.getBoolean("hidden",false);
        int n=0;
        for(final File f:fs){
            if(!hidden&&f.getName().startsWith(".")) continue;
            if(n++>300) break;
            TextView x=new TextView(this);
            x.setText((f.isDirectory()?"📁 ":"📄 ")+f.getName()+(f.isDirectory()?"":"  "+ZipTools.fmt(f.length())));
            x.setTextColor(f.isDirectory()?0xFF9FD8FF:txt()); x.setTextSize(11);
            x.setPadding(dp(4),dp(5),dp(4),dp(5));
            x.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                if(f.isDirectory()){ p.path=f; refresh(p); } else { p.sel=f; fileMenu(p,f); }
            }});
            p.box.addView(x);
        }
        if(n==0){ TextView x=new TextView(this); x.setText("（空目录）"); x.setTextColor(txt()); x.setTextSize(11); p.box.addView(x); }
    }
    private void fileMenu(final Pane p,final File f){
        final String[] ops={"复制/移动到另一栏","重命名","删除（进回收站）","APK 分析","文本查看/编辑","十六进制查看","ZIP 查看/解压","提取 APK 内文件","详细信息"};
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(ops,new DialogInterface.OnClickListener(){
            public void onClick(DialogInterface d,int w){
                switch(w){
                    case 0: move(p,p==L?R:L,false); break;
                    case 1: rename(f,p); break;
                    case 2: delete(f,p); break;
                    case 3: page=1; showPage(); tvApk.setText(ApkInfo.read(f).text); break;
                    case 4: page=4; showPage(); etEd.setText(Editor.readText(f,20000)); etEd.setTag(f); break;
                    case 5: page=4; showPage(); etEd.setText(Editor.hex(f,0,4096)); etEd.setTag(null); break;
                    case 6: page=3; showPage(); tvZip.setText(ZipTools.list(f,120)); break;
                    case 7: extractApk(f); break;
                    default: info(f); break;
                }
            }}).show();
    }
    private void info(File f){
        new AlertDialog.Builder(this).setTitle(f.getName()).setMessage(
            "路径："+f.getAbsolutePath()+"\n大小："+ZipTools.fmt(f.length())
            +"\n可读："+f.canRead()+"　可写："+f.canWrite()+"　隐藏："+f.isHidden()
            +"\n修改时间："+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.CHINA).format(new Date(f.lastModified())))
            .setPositiveButton("关闭",null).show();
    }
    private void rename(final File f,final Pane p){
        final EditText e=new EditText(this); e.setText(f.getName()); e.setTextColor(txt()); e.setPadding(dp(16),dp(10),dp(16),dp(10));
        new AlertDialog.Builder(this).setTitle("重命名").setView(e).setPositiveButton("确定",new DialogInterface.OnClickListener(){
            public void onClick(DialogInterface d,int w){
                File t=new File(f.getParentFile(),e.getText().toString().trim());
                toast(f.renameTo(t)?"已重命名":"失败（检查权限）"); refresh(p);
            }}).setNegativeButton("取消",null).show();
    }
    private void delete(final File f,final Pane p){
        new AlertDialog.Builder(this).setTitle("删除").setMessage("把 "+f.getName()+" 移入本应用回收站？")
            .setPositiveButton("确定",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){
                File bin=new File(getFilesDir(),"回收站"); if(!bin.exists()) bin.mkdirs();
                File t=new File(bin,System.currentTimeMillis()+"_"+f.getName());
                toast(f.renameTo(t)?"已移入回收站":"失败（检查权限）"); refresh(p);
            }}).setNegativeButton("取消",null).show();
    }
    private void move(final Pane from,final Pane to,final boolean cut){
        if(from.sel==null){ toast("先在"+from.tag+"栏点选一个文件"); return; }
        final File f=from.sel;
        File t=new File(to.path,f.getName());
        if(t.exists()){
            new AlertDialog.Builder(this).setTitle("目标已存在").setMessage("覆盖 "+f.getName()+"？")
                .setPositiveButton("覆盖",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){
                    doMove(f,to,cut,from,true); }}).setNegativeButton("取消",null).show();
        } else doMove(f,to,cut,from,false);
    }
    private void doMove(final File f,final Pane to,final boolean cut,final Pane from,final boolean overwrite){
        new Thread(new Runnable(){public void run(){
            File t=new File(to.path,f.getName());
            if(overwrite) delTree(t);
            boolean ok=f.isDirectory()?copyTree(f,t):copyFile(f,t);
            if(ok&&cut) delTree(f);
            runOnUiThread(new Runnable(){public void run(){
                toast(ok?(cut?"已移动":"已复制"):"操作失败（检查权限中心）"); refresh(from); refresh(to);
            }});
        }}).start();
    }
    private static boolean copyFile(File a,File b){
        try{
            InputStream in=new FileInputStream(a); OutputStream o=new FileOutputStream(b);
            byte[] x=new byte[32768]; int n; while((n=in.read(x))>0) o.write(x,0,n);
            o.close(); in.close(); return true;
        }catch(Exception e){ return false; }
    }
    private static boolean copyTree(File a,File b){
        if(!b.mkdirs()&&!b.isDirectory()) return false;
        File[] c=a.listFiles(); if(c==null) return false;
        for(File f:c){ File t=new File(b,f.getName()); if(!(f.isDirectory()?copyTree(f,t):copyFile(f,t))) return false; }
        return true;
    }
    private static void delTree(File f){
        if(f.isDirectory()){ File[] c=f.listFiles(); if(c!=null) for(File x:c) delTree(x); }
        f.delete();
    }
    private void extractApk(final File f){
        new Thread(new Runnable(){public void run(){
            File dir=new File(Environment.getExternalStorageDirectory(),"Download/MT统一管理器-提取");
            if(!dir.exists()) dir.mkdirs();
            final String r=ZipTools.extract(f,dir);
            runOnUiThread(new Runnable(){public void run(){ toast(r); }});
        }}).start();
    }

    // ---------------- 1 APK 分析 ----------------
    private void pageApk(){
        cardTitle("APK 只读分析");
        cardText("对应 MP-Manager 的 APK 信息、OpenManager 的 AXML 能力、Strata 的 APK 编辑入口（本包只做只读）。\n"
            + "可解析：包名/版本、v1/v2/v3/v3.1 签名方案、dex 与 so 架构、清单权限列表、ZIP 条目数。");
        content.addView(button("分析当前选中文件",new View.OnClickListener(){public void onClick(View v){
            File f=L.sel!=null?L.sel:R.sel;
            if(f==null||!f.getName().toLowerCase(Locale.ROOT).endsWith(".apk")){ toast("先在双栏页点选一个 .apk 文件"); return; }
            tvApk.setText("解析中…");
            final File ff=f;
            new Thread(new Runnable(){public void run(){
                final String s=ApkInfo.read(ff).text;
                runOnUiThread(new Runnable(){public void run(){ tvApk.setText(s); }});
            }}).start();
        }}));
        content.addView(button("复制分析结果",new View.OnClickListener(){public void onClick(View v){ copy("APK 分析",tvApk.getText().toString()); }}));
        tvApk=cardText("点上方按钮分析 APK。\n提示：点双栏文件页里的 .apk 也可直接跳来这里。");
    }

    // ---------------- 2 源码库 ----------------
    private void pageSourceLib(){
        if(curPack!=null){ renderPack(curPack); return; }
        cardTitle("源码库 · 四项目完整源码（已装进本 APK）");
        cardText("四个项目的 main 分支完整源码快照原样收录在本 APK 的 assets 里，共约 62MB、11000+ 文件。\n"
            + "可直接浏览每个包的文件树、搜文件名、读取任意源码文本，也可一键把整份 ZIP 导出到 Download。\n"
            + "说明：四家技术栈（Java / Kotlin·Compose）与许可证（GPL-3.0 / AGPL-3.0）不同，"
            + "无法把它们的源码编译成同一个 App，因此采用「完整源码收录 + 统一整合界面」的方式，"
            + "不内嵌它们的二进制。");
        for(final SourceAssets.Pack pk:SourceAssets.PACKS){
            final long sz=SourceAssets.size(this,pk.file);
            TextView t=cardText("【"+pk.name+"】\n仓库："+pk.repo+"\n许可："+pk.license+"　技术栈："+pk.stack
                +"\n源码包："+ZipTools.fmt(sz)+"　文件条目："+SourceAssets.count(this,pk.file));
            t.setBackgroundColor(theme==1?0xFFE8F0FC:0xFF1B2C46);
            t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                curPack=pk; showPage(); }});
            content.addView(button("导出 "+pk.name+" 完整源码 ZIP",new View.OnClickListener(){
                public void onClick(View v){
                    final File dir=new File(Environment.getExternalStorageDirectory(),"Download");
                    new Thread(new Runnable(){public void run(){
                        final String r=SourceAssets.export(MainActivity.this,pk.file,dir);
                        runOnUiThread(new Runnable(){public void run(){ toast(r); }});
                    }}).start();
                }}));
        }
        content.addView(button("一次性导出全部四份源码",new View.OnClickListener(){
            public void onClick(View v){
                final File dir=new File(Environment.getExternalStorageDirectory(),"Download");
                new Thread(new Runnable(){public void run(){
                    final StringBuilder b=new StringBuilder();
                    for(SourceAssets.Pack pk:SourceAssets.PACKS) b.append(SourceAssets.export(MainActivity.this,pk.file,dir)).append('\n');
                    runOnUiThread(new Runnable(){public void run(){
                        new AlertDialog.Builder(MainActivity.this).setTitle("导出完成")
                            .setMessage(b.toString()).setPositiveButton("关闭",null).show();
                    }});
                }}).start();
            }}));
        cardText("导出位置：Download/　提示：需要「所有文件访问」权限，见「权限中心」。");
    }
    private void renderPack(final SourceAssets.Pack pk){
        cardTitle(pk.name+" · 源码浏览");
        cardText("仓库："+pk.repo+"　许可："+pk.license+"　"+pk.stack);
        content.addView(button("← 返回源码库列表",new View.OnClickListener(){public void onClick(View v){
            curPack=null; showPage(); }}));
        final EditText et=input("文件名过滤（如 MainActivity / .gradle / README）","",InputType.TYPE_CLASS_TEXT);
        final TextView out=cardText("正在列出…");
        content.addView(button("列出文件",new View.OnClickListener(){public void onClick(View v){
            List<String> l=SourceAssets.list(MainActivity.this,pk.file,et.getText().toString(),200);
            StringBuilder b=new StringBuilder(pk.name+" · 匹配 "+l.size()+" 项（最多 200）\n\n");
            for(String x:l) b.append(x).append('\n');
            out.setText(b.toString());
        }}));
        final EditText et2=input("要读取的 ZIP 内完整路径（可从上方复制）","",InputType.TYPE_CLASS_TEXT);
        final TextView code=cardText("源码内容会显示在这里");
        content.addView(button("读取该源码文件",new View.OnClickListener(){public void onClick(View v){
            String n=et2.getText().toString().trim();
            if(n.length()==0){ toast("先填 ZIP 内路径"); return; }
            code.setText(SourceAssets.read(MainActivity.this,pk.file,n));
        }}));
        content.addView(button("复制源码内容",new View.OnClickListener(){public void onClick(View v){
            copy("源码",code.getText().toString());
        }}));
        // 默认列出前 30 项
        List<String> l=SourceAssets.list(this,pk.file,"",30);
        StringBuilder b=new StringBuilder(pk.name+" · 前 30 项\n\n");
        for(String x:l) b.append(x).append('\n');
        out.setText(b.toString());
    }

    // ---------------- 2 归档 ----------------
    private void pageZip(){
        cardTitle("ZIP 归档");
        cardText("对应 Strata 的归档浏览与 FreeFileManager 的压缩解压。纯 java.util.zip，支持浏览、解压、创建；"
            + "7z/RAR/带密码归档需原生库，本 APK 未内置。");
        content.addView(button("查看选中 ZIP 内容",new View.OnClickListener(){public void onClick(View v){
            File f=L.sel!=null?L.sel:R.sel;
            if(f==null){ toast("先在双栏页点选文件"); return; }
            tvZip.setText(ZipTools.list(f,120));
        }}));
        content.addView(button("解压选中 ZIP 到左栏目录",new View.OnClickListener(){public void onClick(View v){
            File f=L.sel!=null?L.sel:R.sel;
            if(f==null){ toast("先点选 ZIP"); return; }
            final File ff=f;
            new Thread(new Runnable(){public void run(){
                final String r=ZipTools.extract(ff,new File(L.path,ff.getName().replaceAll("\\.zip$","")));
                runOnUiThread(new Runnable(){public void run(){ tvZip.setText(r); refresh(L); }});
            }}).start();
        }}));
        content.addView(button("把左栏选中文件打包成 ZIP",new View.OnClickListener(){public void onClick(View v){
            if(L.sel==null){ toast("先在左栏点选一个文件"); return; }
            File out=new File(L.path,L.sel.getName()+".zip");
            ArrayList<File> a=new ArrayList<File>(); a.add(L.sel);
            toast(ZipTools.create(a,out)); refresh(L);
        }}));
        tvZip=cardText("归档内容会显示在这里");
    }

    // ---------------- 3 编辑器 ----------------
    private void pageEditor(){
        cardTitle("文本编辑器 / 十六进制查看");
        cardText("对应 FreeFileManager 的文本与 Hex 编辑器、Strata 的代码编辑器、OpenManager 的 HEX 编辑器。\n"
            + "文本上限 2MB，Hex 默认显示前 4KB；保存会直接覆盖原文件。");
        content.addView(button("打开选中文件（文本）",new View.OnClickListener(){public void onClick(View v){
            File f=L.sel!=null?L.sel:R.sel; if(f==null){toast("先点选文件");return;}
            etEd.setTag(f); etEd.setText(Editor.readText(f,20000));
        }}));
        content.addView(button("打开选中文件（Hex 前 4KB）",new View.OnClickListener(){public void onClick(View v){
            File f=L.sel!=null?L.sel:R.sel; if(f==null){toast("先点选文件");return;}
            etEd.setTag(null); etEd.setText(Editor.hex(f,0,4096));
        }}));
        content.addView(button("保存文本到原文件",new View.OnClickListener(){public void onClick(View v){
            Object t=etEd.getTag(); if(!(t instanceof File)){ toast("当前是 Hex 查看，不能保存"); return; }
            toast(Editor.saveText((File)t,etEd.getText().toString()));
        }}));
        content.addView(button("复制内容",new View.OnClickListener(){public void onClick(View v){ copy("编辑器内容",etEd.getText().toString()); }}));
        etEd=new EditText(this); etEd.setTextColor(txt()); etEd.setBackgroundColor(theme==1?0xFFFFFFFF:0xFF101C30);
        etEd.setTextSize(12); etEd.setPadding(dp(10),dp(10),dp(10),dp(10));
        etEd.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etEd.setGravity(Gravity.TOP); etEd.setMinLines(14);
        content.addView(etEd);
    }

    // ---------------- 4 权限中心 ----------------
    private void pagePerm(){
        cardTitle("统一权限中心");
        cardText("四个项目各自散落的权限申请，这里一处看全：每项都写清对应本 APK 的哪个能力、当前是否就绪、点哪去开。\n"
            + "Shizuku / Root 只做状态探测与引导，本 APK 不尝试提权。");
        tvPerm=cardText("");
        refreshPerm();
        for(final PermCenter.P p:PermCenter.check(this)){
            if(p.granted) continue;
            Button q=button("去开启："+p.name,new View.OnClickListener(){public void onClick(View v){
                Intent it=PermCenter.intent(MainActivity.this,p.action);
                if(it==null){ toast("请到系统设置里手动开启"); return; }
                try{ startActivity(it); }catch(Exception e){ toast("无法跳转设置，请手动开启"); }
            }});
            q.setTextSize(11);
            content.addView(q);
        }
        content.addView(button("刷新权限状态",new View.OnClickListener(){public void onClick(View v){
            showPage(); toast("已刷新");
        }}));
        cardTitle("权限说明");
        cardText("· 所有文件访问：Android 11+ 用 MANAGE_EXTERNAL_STORAGE，是双栏与编辑能力的前提\n"
            + "· 通知：仅用于长任务提示，不影响核心功能\n"
            + "· 安装未知应用：本 APK 不主动装包，仅在你手动点 APK 时才可能用到\n"
            + "· 电池优化白名单：大文件复制/解压时防系统冻结\n"
            + "· Shizuku / Root：可选增强，用于 Android/data、obb、/data/data；国内 ROM 还需自启动与后台高耗电白名单");
    }
    private void refreshPerm(){
        if(tvPerm==null) return;
        StringBuilder b=new StringBuilder();
        List<PermCenter.P> l=PermCenter.check(this);
        b.append(PermCenter.summary(this)).append("\n\n");
        for(PermCenter.P p:l){
            b.append(p.granted?"✅ ":"❌ ").append(p.name).append("（").append(p.desc).append("）\n")
             .append("  用于：").append(p.needed).append('\n');
        }
        tvPerm.setText(b.toString());
    }

    // ---------------- 5 项目档案 ----------------
    private void pageSources(){
        cardTitle("整合来源 · "+Sources.ALL.length+" 个项目");
        cardText("四项目技术栈（Java / Kotlin·Compose）与许可证（GPL-3.0 / AGPL-3.0）不同，二进制无法整体合并；"
            + "本 APK 是能力整合的独立实现，不内嵌它们的二进制。点卡片复制仓库地址。");
        for(final Sources.S s:Sources.ALL){
            TextView t=cardText(s.card());
            t.setBackgroundColor(theme==1?0xFFE8F0FC:0xFF1B2C46);
            t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){ copy(s.name,"https://github.com/"+s.repo); }});
        }
        content.addView(button("复制全部仓库清单",new View.OnClickListener(){public void onClick(View v){
            StringBuilder b=new StringBuilder();
            for(Sources.S s:Sources.ALL) b.append(s.name).append("  ").append(s.repo).append("  ").append(s.license).append('\n');
            copy("四项目仓库清单",b.toString());
        }}));
    }

    // ---------------- 6 设置 ----------------
    private void pageSettings(){
        cardTitle("设置");
        final CheckBox c1=new CheckBox(this); c1.setText("浅色主题"); c1.setChecked(theme==1); c1.setTextColor(txt()); content.addView(c1);
        final CheckBox c2=new CheckBox(this); c2.setText("显示隐藏文件"); c2.setChecked(pref.getBoolean("hidden",false)); c2.setTextColor(txt()); content.addView(c2);
        content.addView(button("保存",new View.OnClickListener(){public void onClick(View v){
            theme=c1.isChecked()?1:0;
            pref.edit().putInt("theme",theme).putBoolean("hidden",c2.isChecked()).apply();
            toast("已保存，切页生效");
        }}));
        content.addView(button("查看/清空回收站",new View.OnClickListener(){public void onClick(View v){
            File bin=new File(getFilesDir(),"回收站"); File[] fs=bin.listFiles();
            final int n=fs==null?0:fs.length;
            new AlertDialog.Builder(MainActivity.this).setTitle("回收站（"+n+" 项）")
                .setMessage("清空会永久删除这些文件。")
                .setPositiveButton("清空",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){
                    if(fs!=null) for(File x:fs) delTree(x); toast("已清空");
                }}).setNegativeButton("关闭",null).show();
        }}));
        cardText("MT 统一管理器 v3.0.0\n包名 com.lyu323.mtunified　Android 8.0+\n"
            + "签名证书 SHA-256：3a79e1338496ce7b765ff087dfd56b46c7fe06a255b3cfb0802455b6dd6bf00b\n"
            + "（固定密钥，每次构建一致，可直接覆盖升级；若 vivo 仍提示签名冲突，卸载一次即可）\n"
            + "纯 Java + Android SDK，零第三方库、无网络权限、无广告无追踪、不主动安装任何应用。\n"
            + "固定签名密钥内置于仓库，保证覆盖升级签名一致。\n\n"
            + "边界：smali 回编译、ARSC/AXML 编辑、DEX 修改、7z/RAR/加密保险库、FTP/SMB/WebDAV、"
            + "APK 签名与插件 SDK 需各自原生引擎，本 APK 只做只读分析与本地文件管理。\n"
            + "逆向修改请只针对自己拥有或已获授权的安装包；GPL/AGPL 条款以各上游仓库原文为准。");
    }

    // ---------------- UI 工具 ----------------
    private void cardTitle(String s){
        TextView t=new TextView(this); t.setText(s); t.setTextColor(0xFF7FA8DC);
        t.setTextSize(14); t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(10),0,dp(4)); content.addView(t);
    }
    private TextView cardText(String s){
        TextView t=new TextView(this); t.setText(s); t.setTextColor(txt()); t.setTextSize(12);
        t.setPadding(dp(8),dp(8),dp(8),dp(8)); t.setBackgroundColor(theme==1?0xFFE8EEF7:0xFF152238);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(5),0,dp(5));
        content.addView(t,p); return t;
    }
    private Button button(String s,View.OnClickListener c){
        Button b=new Button(this); b.setText(s); b.setTextSize(12); b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(0xFF2F6FE0); b.setOnClickListener(c);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(5),0,dp(5));
        b.setLayoutParams(p); return b;
    }
    private Button smallBtn(String s,View.OnClickListener c){
        Button b=new Button(this); b.setText(s); b.setTextSize(10); b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(0xFF37558C); b.setOnClickListener(c); return b;
    }
    private LinearLayout.LayoutParams lp(){ return new LinearLayout.LayoutParams(0,-2,1f); }
    private EditText input(String hint,String def,int type){
        EditText e=new EditText(this); e.setHint(hint); e.setText(def); e.setTextColor(txt());
        e.setBackgroundColor(theme==1?0xFFFFFFFF:0xFF101C30); e.setTextSize(12); e.setInputType(type);
        e.setPadding(dp(10),dp(8),dp(10),dp(8)); content.addView(e); return e;
    }
    private int bg(){ return theme==1?0xFFF5F7FA:0xFF0D1522; }
    private int txt(){ return theme==1?0xFF1A2433:0xFFDCE6F2; }
    private int dp(int n){ return (int)(n*getResources().getDisplayMetrics().density); }
    private void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    private void copy(String label,String s){
        android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText(label,s)); toast("已复制 "+label);
    }
}
