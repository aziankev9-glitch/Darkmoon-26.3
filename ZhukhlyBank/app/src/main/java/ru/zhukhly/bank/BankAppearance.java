package ru.zhukhly.bank;

import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.util.Calendar;

/** Personalization UI and persistent appearance settings for the bank. */
final class BankAppearance {
    private final MainActivity a;
    static final String[] THEMES={"Тёмная","Светлая","Красная","Авто","Изумрудная","Сапфировая"};
    private static final String[] ICONS={"Оригинал","Рубин","Обсидиан","Золото","Изумруд","Сапфир","Аметист","Серебро","Неон","Рассвет","Графит","Лёд","Малахит","Бордо","Космос","Платина"};
    // background, surface, accent, foreground, secondary
    private static final int[][] PALETTES={
      {0xff080e16,0xff111d2b,0xffee1838,0xfff4f7fa,0xff96a7b8},
      {0xfff3f5f8,0xffffffff,0xffd21c3a,0xff171e29,0xff647184},
      {0xff24090f,0xff42131f,0xffff526c,0xfffff2f3,0xffd5a6af},
      {0xff080e16,0xff111d2b,0xffee1838,0xfff4f7fa,0xff96a7b8},
      {0xff071c16,0xff102f25,0xff67e2a5,0xffe6fff2,0xff9bc5b1},
      {0xff0a1228,0xff18274a,0xff80aaff,0xffeff4ff,0xffa7b9dc}
    };
    boolean dynamic,amoled,festive,compact,pinned=true,haptic=true;
    int textStep=2,icon=0;
    boolean winter,winterSnow=true,winterDrifts=true,winterGarland=true,winterPlow=false,winterColors=false,winterSanta=false,winterHats=false;
    int winterIntensity=1,winterSize=50,winterSpeed=50;
    private ScrollView scroll;
    private LinearLayout content;
    private int screen=0;
    BankAppearance(MainActivity a){this.a=a;}
    private SharedPreferences prefs(){return a.getPreferences(0);}
    void load(){
      dynamic=prefs().getBoolean("appearanceDynamic",false);
      amoled=prefs().getBoolean("appearanceAmoled",false);
      festive=prefs().getBoolean("appearanceFestive",false);
      compact=prefs().getBoolean("appearanceCompact",false);
      pinned=prefs().getBoolean("appearancePinned",true);
      haptic=prefs().getBoolean("appearanceHaptic",true);
      textStep=Math.max(0,Math.min(4,prefs().getInt("appearanceText",2)));
      icon=activeIcon();
      winter=prefs().getBoolean("winterEnabled",false);winterSnow=prefs().getBoolean("winterSnow",true);winterDrifts=prefs().getBoolean("winterDrifts",true);winterGarland=prefs().getBoolean("winterGarland",true);winterPlow=prefs().getBoolean("winterPlow",false);winterColors=prefs().getBoolean("winterColors",false);winterSanta=prefs().getBoolean("winterSanta",false);winterHats=prefs().getBoolean("winterHats",false);
      winterIntensity=clamp(prefs().getInt("winterIntensity",1),0,2);winterSize=clamp(prefs().getInt("winterSize",50),0,100);winterSpeed=clamp(prefs().getInt("winterSpeed",50),0,100);
      if(a.themeMode<0||a.themeMode>=THEMES.length)a.themeMode=0;
    }
    private void save(){
      prefs().edit().putInt("themeMode",a.themeMode).putBoolean("light",a.light)
        .putBoolean("appearanceDynamic",dynamic).putBoolean("appearanceAmoled",amoled)
        .putBoolean("appearanceFestive",festive).putBoolean("appearanceCompact",compact)
        .putBoolean("appearancePinned",pinned).putBoolean("appearanceHaptic",haptic)
        .putInt("appearanceText",textStep).putInt("appearanceIcon",icon)
        .putBoolean("winterEnabled",winter).putBoolean("winterSnow",winterSnow).putBoolean("winterDrifts",winterDrifts).putBoolean("winterGarland",winterGarland).putBoolean("winterPlow",winterPlow).putBoolean("winterColors",winterColors).putBoolean("winterSanta",winterSanta).putBoolean("winterHats",winterHats).putInt("winterIntensity",winterIntensity).putInt("winterSize",winterSize).putInt("winterSpeed",winterSpeed).apply();
    }
    float textScale(){return new float[]{.88f,.94f,1f,1.08f,1.16f}[textStep];}
    int effectiveTheme(int mode){
      if(mode!=3)return mode;
      return (a.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES?0:1;
    }
    String themeName(){return THEMES[a.themeMode];}
    int systemColor(String name,int fallback){
      try{int res=a.getResources().getIdentifier(name,"color","android");return res==0?fallback:a.getColor(res);}catch(Exception e){return fallback;}
    }
    void apply(){
      int mode=effectiveTheme(a.themeMode);int[] p=PALETTES[mode];a.light=mode==1;
      a.BG=p[0];a.PANEL=p[1];a.RED=p[2];a.WHITE=p[3];a.MUTED=p[4];
      if(dynamic&&Build.VERSION.SDK_INT>=31){
        a.RED=systemColor(a.light?"system_accent1_600":"system_accent1_200",a.RED);
        a.BG=systemColor(a.light?"system_neutral1_10":"system_neutral1_900",a.BG);
        a.PANEL=systemColor(a.light?"system_neutral1_0":"system_neutral1_800",a.PANEL);
      }
      if(amoled&&!a.light){a.BG=Color.BLACK;a.PANEL=blend(Color.BLACK,a.PANEL,.62f);}
    }
    static int blend(int base,int tint,float f){
      return Color.rgb(Math.round(Color.red(base)*(1-f)+Color.red(tint)*f),Math.round(Color.green(base)*(1-f)+Color.green(tint)*f),Math.round(Color.blue(base)*(1-f)+Color.blue(tint)*f));
    }
    static int onColor(int c){
      double r=Color.red(c)/255.,g=Color.green(c)/255.,b=Color.blue(c)/255.;
      r=r<=.04045?r/12.92:Math.pow((r+.055)/1.055,2.4);g=g<=.04045?g/12.92:Math.pow((g+.055)/1.055,2.4);b=b<=.04045?b/12.92:Math.pow((b+.055)/1.055,2.4);
      return .2126*r+.7152*g+.0722*b>.179?0xff11141a:Color.WHITE;
    }
    int accentText(){return a.light?blend(a.RED,0xff101820,.22f):blend(a.RED,Color.WHITE,.18f);}
    int tintedSurface(){return blend(a.PANEL,a.RED,a.light?.10f:.17f);}
    boolean isOpen(){return screen!=0;}
    void close(){screen=0;}
    void back(){if(screen==2||screen==3)open();else{close();a.show("Главная");}}
    void refresh(){if(screen==2)showIcons();else if(screen==3)renderWinter(true);else if(screen==1)render(false,true);}
    void open(){render(false,false);}
    void showIcons(){render(true,false);}
    private int dp(int n){return a.dp(n);}
    private TextView text(String v,int sp,int color,boolean bold){return a.txt(v,sp,color,bold);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout l,View v){a.add(l,v);}
    private void pad(View v,int l,int t,int r,int b){a.pad(v,l,t,r,b);}
    private void gap(LinearLayout l,int n){l.addView(new View(a),new LinearLayout.LayoutParams(1,dp(n)));}
    private GradientDrawable background(int color,int radius,int border){GradientDrawable d=a.shape(color,radius);if(border!=0)d.setStroke(dp(1),border);return d;}
    private int border(){return blend(a.PANEL,a.WHITE,.13f);}
    private void title(String value){TextView t=text(value,14,a.MUTED,true);pad(t,2,18,0,9);add(content,t);}
    private void changed(){a.applyTheme();save();if(screen==3)renderWinter(true);else render(screen==2,true);}
    private void render(boolean icons,boolean keepScroll){
      int y=keepScroll&&scroll!=null?scroll.getScrollY():0;screen=icons?2:1;
      LinearLayout shell=column();shell.setBackgroundColor(a.BG);
      install(shell);
      LinearLayout header=row();pad(header,14,12,14,10);
      TextView back=text("‹",32,a.WHITE,true);back.setGravity(Gravity.CENTER);header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));back.setContentDescription("Назад");back.setOnClickListener(v->back());
      LinearLayout titles=column();header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
      add(titles,text(icons?"Иконка приложения":"Оформление",22,a.WHITE,true));
      if(!icons)add(titles,text("Темы и вариации иконок",11,a.MUTED,false));
      TextView done=text("Готово",14,accentText(),true);pad(done,8,12,6,12);header.addView(done);done.setOnClickListener(v->{close();a.show("Главная");});add(shell,header);
      scroll=new ScrollView(a);scroll.setFillViewport(true);scroll.setClipToPadding(false);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
      content=column();pad(content,18,4,18,30);scroll.addView(content);
      if(icons)iconContent();else settingsContent();
      if(y>0){ScrollView current=scroll;current.post(()->current.scrollTo(0,y));}
    }
    private void settingsContent(){
      LinearLayout hero=column();pad(hero,17,17,17,15);GradientDrawable heroBg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{tintedSurface(),a.PANEL});heroBg.setCornerRadius(dp(23));heroBg.setStroke(dp(1),border());hero.setBackground(heroBg);add(content,hero);
      LinearLayout summary=row();ImageView logo=new ImageView(a);logo.setImageResource(iconResource(icon));summary.addView(logo,new LinearLayout.LayoutParams(dp(52),dp(52)));LinearLayout info=column();pad(info,13,0,0,0);summary.addView(info,new LinearLayout.LayoutParams(0,-2,1));add(info,text("Твой стиль банка",19,a.WHITE,true));add(info,text(themeName()+"  •  "+ICONS[icon],12,a.MUTED,false));add(hero,summary);
      title("Цветовая тема");
      int[] order={3,1,0,2,4,5};
      for(int k=0;k<order.length;k+=2){LinearLayout r=row();gap(content,8);add(content,r);for(int j=k;j<Math.min(k+2,order.length);j++){final int mode=order[j];LinearLayout cell=column();pad(cell,11,11,11,12);boolean selected=a.themeMode==mode;GradientDrawable d=background(a.PANEL,18,selected?a.RED:border());if(selected)d.setStroke(dp(2),a.RED);cell.setBackground(d);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(j==k)lp.rightMargin=dp(8);r.addView(cell,lp);
        cell.addView(new ThemeSample(mode),new LinearLayout.LayoutParams(-1,dp(65)));
        gap(cell,8);TextView name=text(THEMES[mode]+(selected?"  ✓":""),14,selected?accentText():a.WHITE,true);add(cell,name);
        cell.setContentDescription("Тема "+THEMES[mode]+(selected?", выбрана":""));cell.setOnClickListener(v->{a.themeMode=mode;changed();});
      }}
      title("Дополнительно");
      toggle("Material You","Цвета системных обоев · Android 12+",dynamic,Build.VERSION.SDK_INT>=31,v->dynamic=v);
      toggle("AMOLED","Чистый чёрный фон в тёмных темах",amoled,true,v->amoled=v);
      toggle("Праздничное оформление","Анимированная гирлянда до 30 января",festive,true,v->festive=v);
      LinearLayout winterRow=row();pad(winterRow,14,15,14,15);winterRow.setBackground(background(tintedSurface(),20,border()));TextView snowIcon=text("❄",30,0xff91c9ff,true);snowIcon.setGravity(Gravity.CENTER);winterRow.addView(snowIcon,new LinearLayout.LayoutParams(dp(44),dp(44)));LinearLayout winterCopy=column();pad(winterCopy,12,0,5,0);winterRow.addView(winterCopy,new LinearLayout.LayoutParams(0,-2,1));add(winterCopy,text("Зимнее оформление",16,a.WHITE,true));add(winterCopy,text(winter?"Включено · настроить снег и украшения":"Снег, сугробы и праздничные эффекты",12,a.MUTED,false));winterRow.addView(text("›",25,accentText(),true));add(content,winterRow);winterRow.setOnClickListener(v->renderWinter(false));
      title("Размер текста");
      LinearLayout block=column();pad(block,15,14,15,15);block.setBackground(background(a.PANEL,20,border()));add(content,block);
      TextView example=text("Баланс  125 000,00 ₽",21,a.WHITE,true);add(block,example);
      SeekBar size=new SeekBar(a);size.setMax(4);size.setProgress(textStep);size.setProgressTintList(ColorStateList.valueOf(a.RED));size.setThumbTintList(ColorStateList.valueOf(a.RED));add(block,size);
      LinearLayout labels=row();TextView small=text("Меньше",11,a.MUTED,false),normal=text(sizeLabel(textStep),11,accentText(),true),large=text("Больше",11,a.MUTED,false);labels.addView(small,new LinearLayout.LayoutParams(0,-2,1));normal.setGravity(Gravity.CENTER);labels.addView(normal,new LinearLayout.LayoutParams(0,-2,1));large.setGravity(Gravity.END);labels.addView(large,new LinearLayout.LayoutParams(0,-2,1));add(block,labels);
      size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int i,boolean user){if(user){textStep=i;example.setTextSize(21*textScale());normal.setText(sizeLabel(i));save();}}public void onStopTrackingTouch(SeekBar s){changed();}});
      title("Внешний вид интерфейса");
      LinearLayout layout=row();add(content,layout);for(int i=0;i<2;i++){final boolean compactChoice=i==1;boolean selected=compact==compactChoice;TextView option=text(i==0?"▤  Обычный":"▦  Компактный",12,selected?accentText():a.WHITE,true);option.setGravity(Gravity.CENTER);pad(option,7,18,7,18);option.setBackground(background(selected?tintedSurface():a.PANEL,16,selected?a.RED:border()));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i==0)lp.rightMargin=dp(8);layout.addView(option,lp);option.setOnClickListener(v->{compact=compactChoice;changed();});}
      gap(content,10);toggle("Закрепить нижнее меню","Панель навигации остаётся на экране при прокрутке",pinned,true,v->pinned=v);
      toggle("Вибрация","Тактильный отклик при нажатиях",haptic,true,v->haptic=v);
      title("Иконка приложения");
      LinearLayout iconRow=row();pad(iconRow,14,13,14,13);iconRow.setBackground(background(a.PANEL,20,border()));ImageView iv=new ImageView(a);iv.setImageResource(iconResource(icon));iconRow.addView(iv,new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout copy=column();pad(copy,13,0,0,0);iconRow.addView(copy,new LinearLayout.LayoutParams(0,-2,1));add(copy,text(ICONS[icon],16,a.WHITE,true));add(copy,text("16 вариантов для рабочего стола",12,a.MUTED,false));iconRow.addView(text("›",25,accentText(),true));add(content,iconRow);iconRow.setOnClickListener(v->showIcons());
    }
    private String sizeLabel(int i){return new String[]{"Мелкий","Небольшой","Обычный","Крупный","Очень крупный"}[i];}
    interface Change {void set(boolean v);}
    private void toggle(String name,String description,boolean checked,boolean enabled,Change callback){
      LinearLayout card=row();pad(card,14,14,12,14);card.setBackground(background(a.PANEL,20,border()));LinearLayout copy=column();card.addView(copy,new LinearLayout.LayoutParams(0,-2,1));add(copy,text(name,15,a.WHITE,true));gap(copy,4);add(copy,text(description,12,a.MUTED,false));
      Switch sw=new Switch(a);sw.setChecked(checked);sw.setEnabled(enabled);sw.setContentDescription(name);sw.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{onColor(a.RED),a.MUTED}));sw.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{a.RED,border()}));card.addView(sw);
      sw.setOnCheckedChangeListener((b,v)->{callback.set(v);changed();});card.setOnClickListener(v->{if(enabled)sw.setChecked(!sw.isChecked());});if(!enabled)card.setAlpha(.55f);add(content,card);gap(content,8);
    }
    private ComponentName alias(int i){return new ComponentName(a.getPackageName(),a.getPackageName()+".Launcher"+i);}
    private int activeIcon(){
      PackageManager pm=a.getPackageManager();
      for(int i=0;i<ICONS.length;i++){int state=pm.getComponentEnabledSetting(alias(i));if(state==PackageManager.COMPONENT_ENABLED_STATE_ENABLED)return i;}
      return 0;
    }
    int iconResource(int i){if(i==0)return R.drawable.zh_icon;int res=a.getResources().getIdentifier("appearance_icon_"+i,"drawable",a.getPackageName());return res==0?R.drawable.zh_icon:res;}
    private void changeIcon(int next){
      if(next==icon)return;
      PackageManager pm=a.getPackageManager();int previous=icon;
      try{
        pm.setComponentEnabledSetting(alias(next),PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
        for(int i=0;i<ICONS.length;i++)if(i!=next)pm.setComponentEnabledSetting(alias(i),PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
        icon=next;save();Toast.makeText(a,"Иконка изменена. Обновление рабочего стола может занять время.",Toast.LENGTH_LONG).show();render(true,true);
      }catch(Exception e){try{pm.setComponentEnabledSetting(alias(previous),PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);if(next!=previous)pm.setComponentEnabledSetting(alias(next),PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);}catch(Exception ignored){}Toast.makeText(a,"Не удалось изменить иконку",Toast.LENGTH_SHORT).show();}
    }
    private void iconContent(){
      LinearLayout preview=column();preview.setGravity(Gravity.CENTER);pad(preview,16,26,16,22);
      GradientDrawable hero=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{blend(a.PANEL,a.RED,.22f),a.PANEL,blend(a.PANEL,a.BG,.45f)});hero.setCornerRadius(dp(26));hero.setStroke(dp(1),blend(a.PANEL,a.RED,.48f));preview.setBackground(hero);
      ImageView iv=new ImageView(a);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setImageResource(iconResource(icon));preview.addView(iv,new LinearLayout.LayoutParams(dp(132),dp(132)));gap(preview,8);
      TextView current=text(ICONS[icon],24,a.WHITE,true);current.setGravity(Gravity.CENTER);add(preview,current);gap(preview,6);
      TextView active=text("✓  Текущая иконка",12,accentText(),true);active.setGravity(Gravity.CENTER);pad(active,12,7,12,7);active.setBackground(background(tintedSurface(),16,border()));preview.addView(active,new LinearLayout.LayoutParams(-2,-2));add(content,preview);
      title("Коллекция иконок");
      for(int k=0;k<ICONS.length;k+=3){LinearLayout r=row();r.setGravity(Gravity.TOP);add(content,r);
        for(int j=k;j<k+3;j++){if(j>=ICONS.length){View space=new View(a);LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(0,1,1);if(j<k+2)slp.rightMargin=dp(8);r.addView(space,slp);continue;}final int index=j;boolean chosen=index==icon;
          LinearLayout cell=column();cell.setGravity(Gravity.CENTER);pad(cell,4,9,4,12);GradientDrawable b=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{chosen?tintedSurface():a.PANEL,blend(a.PANEL,a.BG,.28f)});b.setCornerRadius(dp(19));b.setStroke(dp(chosen?2:1),chosen?a.RED:border());cell.setBackground(b);
          LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(j<k+2)lp.rightMargin=dp(8);r.addView(cell,lp);
          ImageView img=new ImageView(a);img.setImageResource(iconResource(index));img.setScaleType(ImageView.ScaleType.FIT_CENTER);cell.addView(img,new LinearLayout.LayoutParams(dp(82),dp(82)));
          gap(cell,7);TextView label=text(ICONS[index],12,chosen?accentText():a.WHITE,chosen);label.setGravity(Gravity.CENTER);label.setMaxLines(1);add(cell,label);
          if(chosen){TextView check=text("Выбрано",10,accentText(),true);check.setGravity(Gravity.CENTER);add(cell,check);}else{gap(cell,13);}
          cell.setContentDescription("Иконка "+ICONS[index]+(chosen?", выбрана":""));cell.setOnClickListener(v->changeIcon(index));
        }gap(content,10);}
      TextView tip=text("Иконка меняется на рабочем столе Android. Некоторые лаунчеры обновляют её с задержкой.",12,a.MUTED,false);pad(tip,3,8,3,6);add(content,tip);
    }
    private final class ThemeSample extends View {
      private final int mode;private final Paint p=new Paint(3);
      ThemeSample(int m){super(a);mode=m;}
      void rect(Canvas c,float l,float t,float r,float b,float radius,int color){p.setColor(color);c.drawRoundRect(l,t,r,b,radius,radius,p);}
      @Override protected void onDraw(Canvas c){super.onDraw(c);int[] colors=PALETTES[effectiveTheme(mode)];float w=getWidth(),h=getHeight(),q=dp(5);rect(c,0,0,w,h,dp(10),colors[0]);rect(c,q,q,w-q,h*.62f,dp(7),colors[1]);rect(c,q*2,q*2,w*.56f,q*3,dp(2),colors[3]);rect(c,q*2,q*4,w*.35f,q*5,dp(2),colors[4]);rect(c,q,h*.71f,w*.55f,h-q,dp(5),colors[2]);rect(c,w*.61f,h*.71f,w-q,h-q,dp(5),colors[1]);}
    }
    static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
    void install(LinearLayout target){
      if(!winter){a.setContentView(target);decorate(target);return;}
      FrameLayout frame=new FrameLayout(a);frame.setBackgroundColor(a.BG);a.setContentView(frame);frame.addView(target,new FrameLayout.LayoutParams(-1,-1));
      if(winterGarland)target.addView(new Garland(),0,new LinearLayout.LayoutParams(-1,dp(23)));
      WinterDecor.install(target,this);if(winterSnow||winterPlow||winterSanta){WinterEffects effect=new WinterEffects(a,this,target);frame.addView(effect,new FrameLayout.LayoutParams(-1,-1));}
    }
    private void renderWinter(boolean keep){
      int y=keep&&scroll!=null?scroll.getScrollY():0;screen=3;LinearLayout shell=column();shell.setBackgroundColor(a.BG);install(shell);
      LinearLayout head=row();pad(head,14,12,14,10);TextView back=text("‹",32,a.WHITE,true);back.setGravity(Gravity.CENTER);head.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));back.setOnClickListener(v->open());TextView heading=text("Зимнее оформление",22,a.WHITE,true);head.addView(heading,new LinearLayout.LayoutParams(0,-2,1));TextView done=text("Готово",14,accentText(),true);pad(done,8,12,6,12);head.addView(done);done.setOnClickListener(v->{close();a.show("Главная");});add(shell,head);
      scroll=new ScrollView(a);scroll.setFillViewport(true);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=column();pad(content,18,4,18,28);scroll.addView(content);
      LinearLayout hero=column();pad(hero,18,18,18,18);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{blend(a.PANEL,0xff3374bc,a.light?.16f:.34f),a.PANEL});g.setCornerRadius(dp(24));g.setStroke(dp(1),border());hero.setBackground(g);add(content,hero);
      TextView badge=text("❄",46,a.light?0xff236ca9:0xffc9e8ff,true);badge.setGravity(Gravity.CENTER);add(hero,badge);TextView label=text("Зима в Жухлом Банке",20,a.WHITE,true);label.setGravity(Gravity.CENTER);add(hero,label);TextView note=text("Настрой снег и украшения. Эффекты работают с любой цветовой темой.",13,a.MUTED,false);note.setGravity(Gravity.CENTER);pad(note,0,6,0,0);add(hero,note);
      gap(content,12);toggle("Зимние эффекты","Включить оформление во всех основных разделах банка",winter,true,v->winter=v);
      title("Снегопад");toggle("Падающий снег","Плавные снежинки поверх интерфейса",winterSnow,true,v->winterSnow=v);
      LinearLayout intensity=row();add(content,intensity);String[] labels={"Лёгкий","Обычный","Метель"};for(int i=0;i<3;i++){final int index=i;boolean selected=winterIntensity==i;TextView choice=text(labels[i],13,selected?accentText():a.WHITE,true);choice.setGravity(Gravity.CENTER);pad(choice,2,14,2,14);choice.setBackground(background(selected?tintedSurface():a.PANEL,14,selected?a.RED:border()));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i<2)lp.rightMargin=dp(6);intensity.addView(choice,lp);choice.setOnClickListener(v->{winterIntensity=index;changed();});}
      gap(content,10);winterSlider("Размер снежинок",winterSize,true);gap(content,8);winterSlider("Скорость снегопада",winterSpeed,false);
      title("Украшения");toggle("Сугробы","Снежные шапки на карточках и кнопках",winterDrifts,true,v->winterDrifts=v);
      toggle("Гирлянда","Цветные огни вверху экрана",winterGarland,true,v->winterGarland=v);
      toggle("Снегоуборщик","Маленькая машина проезжает внизу экрана",winterPlow,true,v->winterPlow=v);
      toggle("Цветные снежинки","Мягкие голубые, розовые и золотистые оттенки",winterColors,true,v->winterColors=v);
      toggle("Дед Мороз и искры","Праздничные сани и мерцающий след",winterSanta,true,v->winterSanta=v);
      toggle("Шапки на иконках","Новогодние колпачки на небольших значках",winterHats,true,v->winterHats=v);
      if(y>0){ScrollView current=scroll;current.post(()->current.scrollTo(0,y));}
    }
    private void winterSlider(String name,int value,boolean size){LinearLayout block=column();pad(block,14,12,14,8);block.setBackground(background(a.PANEL,18,border()));LinearLayout line=row();TextView title=text(name,14,a.WHITE,true);line.addView(title,new LinearLayout.LayoutParams(0,-2,1));TextView number=text(value+"%",12,accentText(),true);line.addView(number);add(block,line);SeekBar seek=new SeekBar(a);seek.setMax(100);seek.setProgress(value);seek.setProgressTintList(ColorStateList.valueOf(a.RED));seek.setThumbTintList(ColorStateList.valueOf(a.RED));add(block,seek);add(content,block);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar bar){}public void onProgressChanged(SeekBar bar,int v,boolean user){if(user){if(size)winterSize=v;else winterSpeed=v;number.setText(v+"%");}}public void onStopTrackingTouch(SeekBar bar){save();}});}
    private boolean holiday(){Calendar c=Calendar.getInstance();int m=c.get(Calendar.MONTH),d=c.get(Calendar.DAY_OF_MONTH);return m==Calendar.DECEMBER||(m==Calendar.JANUARY&&d<=30);}
    void decorate(LinearLayout target){if(festive&&holiday())target.addView(new Garland(),new LinearLayout.LayoutParams(-1,dp(24)));}
    private final class Garland extends View{
      final Paint p=new Paint(3);final int[] colors={0xffff526c,0xffffd66b,0xff56e6b1,0xff6aabff,0xffbf94ff};
      Garland(){super(a);}
      private float px(float n){return n*getResources().getDisplayMetrics().density;}
      @Override protected void onDraw(Canvas c){
        super.onDraw(c);float w=getWidth(),h=getHeight();p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(px(1));p.setColor(0xff6f7d88);Path line=new Path();line.moveTo(0,h*.12f);line.quadTo(w*.5f,h*.48f,w,h*.12f);c.drawPath(line,p);p.setStyle(Paint.Style.FILL);
        float phase=android.os.SystemClock.uptimeMillis()/700f;int count=Math.max(8,(int)(w/px(24)));for(int i=0;i<count;i++){float u=(i+.5f)/count,x=u*w,y=h*(.12f+.72f*u*(1-u));int color=colors[i%colors.length];float glow=(float)(.72+.28*Math.sin(phase+i*.87));float cy=y+px(9),radius=px(10);
          int halo=Color.argb((int)(85*glow),Color.red(color),Color.green(color),Color.blue(color));p.setShader(new RadialGradient(x,cy,radius,halo,Color.TRANSPARENT,Shader.TileMode.CLAMP));c.drawCircle(x,cy,radius,p);p.setShader(null);
          p.setColor(0xff48505a);c.drawRoundRect(x-px(2.5f),y,x+px(2.5f),y+px(5),px(1),px(1),p);
          p.setShader(new LinearGradient(x-px(3),cy-px(5),x+px(3),cy+px(5),blend(color,Color.WHITE,.45f),blend(color,0xff223044,.36f),Shader.TileMode.CLAMP));p.setAlpha((int)(180+75*glow));c.drawOval(x-px(3.4f),y+px(4),x+px(3.4f),y+px(14),p);p.setAlpha(255);p.setShader(null);p.setColor(0x99ffffff);c.drawOval(x-px(1.8f),y+px(5),x-px(.4f),y+px(8.5f),p);
        }if(isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(80);
      }
    }
}
