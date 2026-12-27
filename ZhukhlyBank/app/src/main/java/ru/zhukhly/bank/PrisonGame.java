package ru.zhukhly.bank;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/** Original prison RPG. Local progression; all RUB are fictional bank funds. */
final class PrisonGame {
    static final String KEY="prisonRpgStateV1";
    static final int PAPER=0xffe6decb, MUTED=0xff9fa9a7, ACCENT=0xffe0b56d, PANEL=0xff222b2e, BG=0xff10191d, GREEN=0xff78d3a6;
    private static final long E_PERIOD=300000L,H_PERIOD=600000L;
    private static final String[] ROOM={"Базовая камера","Обустроенная камера","Уютная камера","Личные апартаменты","Винтаж","Сапфировый люкс","Изумрудный люкс","Рубиновая резиденция","VIP · Рыжий кот","VIP · Кино и карты","Кабинет начальника","Тюремная кухня"};
    private static final int[] ROOM_COST={15,55,150,300,600,1200,2500,4000,6500,9000,12000};
    private static final int CAN_PRICE=1000, MAX_CANS=1000000;
    private static final String[] BOSS={"Кирпич","Сизый","Махно","Лютый","Шайба","Бурят","Бандяк","Гризли","Дядя Миша","Клёпа","Боксёр","Порох","Крюк","Шахтёр","Баркас","Фитиль","Сварог","Ринг","Лом","Шторм","Седой","Трос","Графит","Мотор","Капрал","Сапсан","Бетон","Гул","Бочонок","Хриплый","Ястреб","Бампер","Уголёк","Латунь","Шрам","Домкрат","Факел","Корсар","Стрелок","Медяк","Рикошет","Кулак","Прут","Легион","Кузнец","Север","Снегирь","Холод","Тайга","Ледокол","Буран","Валун","Полюс","Иней","Морж","Сибиряк","Кедр","Каюр","Шип","Сугроб","Барс","Лавина","Ветер","Зимник","Туман","Клык","Кочевник","Дым","Северный Лис","Скала","Капкан","Крепыш","Филин","Гром","Белый Волк","Торос","Вьюга","Гранит","Хозяин Льда","Стужа","Ермак","Бригадир","Гвоздодёр","Мастер","Слесарь","Горн","Молот","Клин","Титан","Пресс","Ротор","Бронза","Дизель","Турбина","Поршень","Кувалда","Механик","Танк","Кран","Сплав","Кокс","Литейщик","Никель","Утёс","Ударник","Рельс","Сталь","Кратер","Медведь","Наковальня","Бык","Грузчик","Локомотив","Колосс","Лава","Магнит","Атлант","Князь","Лорд","Червонец","Дилер","Туз","Агат","Фокусник","Монах","Атаман","Бархат","Барон","Бриллиант","Казначей","Сокол","Патрон","Маркиз","Магнат","Арбитр","Режиссёр","Сенатор","Дипломат","Оникс","Маэстро","Кардинал","Регент","Консул","Канцлер","Призрак","Кукловод","Хранитель","Император","Тень","Архитектор","Банкир","Золотой Зуб","Жухлый Батя"};
    private static final int[] BOSS_LEVEL=new int[BOSS.length],BOSS_HP=new int[BOSS.length],BOSS_PRIZE=new int[BOSS.length];
    static {
        for(int i=0;i<BOSS.length;i++){
            BOSS_LEVEL[i]=i==0?1:i==1?3:6+(i-2)*2;
            BOSS_HP[i]=i==0?85:i==1?160:i==2?270:(40+i*7)*(7+i%5+(i%9==8?4:0));
            BOSS_PRIZE[i]=i==0?7000:i==1?25000:i==2?70000:(50000+i*15000)*(i%9==8?3:1);
        }
    }
    private static final String[] HAND={"Пустые руки","Чётки","Кружка чая","Кастет","Жухлое молоко"};
    private static final int[] HAND_PRICE={0,0,900,4500,1200};
    private static final String[] TABS={"Камера","Двор","Задания","Боссы","Лавка"};
    private final MainActivity a;
    private final SharedPreferences prefs;
    private final Dialog dialog;
    private State state;
    private LinearLayout shell,content,header;
    private ScrollView scroll;
    private int tab=0,selection=0;
    private boolean closed;
    private final Handler timer=new Handler(Looper.getMainLooper());private TextView healthValue,energyValue,recoveryText,trainButton,workButton,cleanButton;private ProgressBar healthBar,energyBar;
    private final Runnable tick=new Runnable(){public void run(){if(closed)return;if(!state.name.isEmpty()&&dialog.isShowing()){long now=System.currentTimeMillis();if(state.day!=today()||state.energy<100&&now-state.energyAt>=E_PERIOD||state.health<100&&now-state.healthAt>=H_PERIOD)refreshState();updateTimers();}timer.postDelayed(this,1000);}};
    private Bitmap heroes,rooms,rooms2,rooms3,wardrobeArt,dealerArt,motionArt,stoolArt,tvArt,tattooArtistArt,tattooFlashArt,poor2Art,shoeArt;

    static void open(MainActivity a){new PrisonGame(a).open();}
    private PrisonGame(MainActivity activity){
        a=activity;prefs=a.getPreferences(0);state=State.read(prefs.getString(KEY,""));
        int res=a.getResources().getIdentifier("prison_heroes","drawable",a.getPackageName());
        if(res!=0){try{heroes=BitmapFactory.decodeResource(a.getResources(),res);}catch(Exception ignored){}}
        int bgRes=a.getResources().getIdentifier("prison_rooms","drawable",a.getPackageName());if(bgRes!=0){try{rooms=BitmapFactory.decodeResource(a.getResources(),bgRes);}catch(Exception ignored){}}
        int bg2Res=a.getResources().getIdentifier("prison_rooms2","drawable",a.getPackageName());if(bg2Res!=0){try{rooms2=BitmapFactory.decodeResource(a.getResources(),bg2Res);}catch(Exception ignored){}}
        int bg3Res=a.getResources().getIdentifier("prison_rooms3","drawable",a.getPackageName());if(bg3Res!=0){try{rooms3=BitmapFactory.decodeResource(a.getResources(),bg3Res);}catch(Exception ignored){}}
        cellArt=decode("prison_cell");wardrobeArt=decode("prison_wardrobe");dealerArt=decode("prison_dealer");motionArt=decode("prison_motion");stoolArt=decode("prison_stool");tvArt=decode("prison_tv");tattooArtistArt=decode("prison_tattoo_artist");tattooFlashArt=decode("prison_tattoo_flash");poor2Art=decode("prison_poor2");shoeArt=decode("prison_shoes");
        dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
    }

    private Bitmap decode(String name){int id=a.getResources().getIdentifier(name,"drawable",a.getPackageName());if(id==0)return null;try{BitmapFactory.Options opts=new BitmapFactory.Options();if(name.equals("prison_stool")||name.equals("prison_dealer")||name.equals("prison_tattoo_artist"))opts.inSampleSize=2;return BitmapFactory.decodeResource(a.getResources(),id,opts);}catch(Exception e){return null;}}
    private static final String[] BRANDS={"Без бренда","Nike","adidas","Gucci","Zara","Bershka","H&M","Pull&Bear","Calvin Klein","Lacoste","Puma","Reebok","New Balance"};
    private static final String[] CATEGORIES={"Тапочки","Нижнее бельё","Штаны и шорты","Футболки и майки"};
    private static final int CIG_PRICE=200, MAX_CIG=1000000;
    private static int itemCount(int slot){return BRANDS.length*(slot>=2?2:1);}
    private static int itemCost(int slot,int id){int b=(id-1)%BRANDS.length;return 5+slot*3+(b==3?35:b==8||b==9?22:b==0?0:8+b*2)+(id>BRANDS.length?5:0);}
    private static int itemBonus(int slot,int id){return id==0?0:1+itemCost(slot,id)/10;}
    private static String itemName(int slot,int id,int hero){if(id==0)return slot==0?"Босиком":slot==1?"Базовое бельё":"Не надето";String brand=BRANDS[(id-1)%BRANDS.length];String type=slot==0?"Тапочки":slot==1?(hero==0?"Боксеры":"Комплект белья"):slot==2?(id>BRANDS.length?"Шорты":"Брюки"):(id>BRANDS.length?"Майка":"Футболка");return type+" · "+brand;}
    private static final String[] TAT_ZONES={"Левое предплечье","Правое предплечье","Левое плечо","Правое плечо","Грудь","Левая голень","Правая голень","Спина"};
    private static final String[] TAT_NAMES={"Ворон","Роза","Компас","Горы","Волк","Якорь","Песочные часы","Молния","Змея и цветок","Дубовая ветвь","Музыка","Луна и волны","Узел","Разорванная цепь","Часы","Феникс"};
    private static final String[] TAT_DESC={"Наблюдательность и терпение.","Память о близких.","Не потерять свой путь.","Стойкость перед трудностями.","Самостоятельность и выдержка.","Опора в сложные времена.","Ценность каждого мгновения.","Быстрота и решительность.","Способность начать заново.","Корни и упорство.","Свобода мысли.","Спокойствие среди перемен.","Верность обещаниям.","Свобода от прошлого.","Дисциплина и точность.","Возрождение после поражений."};
    private static int tattooCost(int id,int zone){return 12+id*4+(zone==4||zone==7?12:0);}
    private static int tattooPower(int id){return id==0?0:1+id/4;}
    static final class State {
        String name=""; int hero=0, xp=0, respect=0, strength=10, energy=100, health=100, room=0, unlockedRoom=0, outfit=0, hand=1, handOwned=1, cans=0;
        int cigarettes=0; int[] equipped=new int[4]; long[] purchased=new long[4]; boolean legacyClothes=false;int[] ink=new int[TAT_ZONES.length];long[] inkOwned=new long[TAT_ZONES.length];
        int gearBonus(){int b=0;for(int i=0;i<4;i++)b+=itemBonus(i,equipped[i]);return b;}
        int inkBonus(){int b=0;for(int id:ink)if(id>0)b+=tattooPower(id)+cleared/9;return b;}
        int power(){return strength+gearBonus()+inkBonus();}
        int look(){if(legacyClothes&&equipped[2]==0&&equipped[3]==0)return outfit==1?3:2;if(equipped[2]>0||equipped[3]>0){if(equipped[2]>BRANDS.length||equipped[3]>BRANDS.length)return 1;if(gearBonus()>=8)return 3;return 2;}return equipped[0]>0?1:0;}
        boolean boughtOutfit=false, boughtTattoo=false, tattoo=false, radio=false;
        int dailyCount=0, day=0, claimedDay=0, cleared=0, bossHp=85, totalTasks=0;
        long energyAt=System.currentTimeMillis(), healthAt=energyAt, trainAt=0, workAt=0, cleanAt=0;
        int level(){return 1+xp/100;}
        JSONObject json(){
            JSONObject o=new JSONObject();
            try{for(int i=0;i<ink.length;i++)o.put("ink"+i,ink[i]).put("inkOwned"+i,inkOwned[i]);for(int i=0;i<4;i++)o.put("gear"+i,equipped[i]).put("owned"+i,purchased[i]);o.put("cigarettes",cigarettes).put("legacyClothes",legacyClothes).put("name",name).put("hero",hero).put("xp",xp).put("respect",respect).put("strength",strength).put("energy",energy).put("health",health).put("room",room).put("unlockedRoom",unlockedRoom).put("cans",cans).put("outfit",outfit).put("hand",hand).put("handOwned",handOwned).put("boughtOutfit",boughtOutfit).put("boughtTattoo",boughtTattoo).put("tattoo",tattoo).put("radio",radio).put("dailyCount",dailyCount).put("day",day).put("claimedDay",claimedDay).put("cleared",cleared).put("bossHp",bossHp).put("totalTasks",totalTasks).put("energyAt",energyAt).put("healthAt",healthAt).put("trainAt",trainAt).put("workAt",workAt).put("cleanAt",cleanAt);}catch(Exception e){throw new IllegalStateException(e);}
            return o;
        }
        State copy(){return read(json().toString());}
        static int bound(int n,int min,int max){return Math.max(min,Math.min(max,n));}
        static State read(String raw){
            State s=new State();if(raw.isEmpty())return s;
            try{JSONObject o=new JSONObject(raw);s.name=o.optString("name","").trim();if(s.name.length()>24)s.name=s.name.substring(0,24);
                for(int i=0;i<s.ink.length;i++){s.inkOwned[i]=o.optLong("inkOwned"+i)&0x1ffffL;int id=bound(o.optInt("ink"+i),0,TAT_NAMES.length);s.ink[i]=id==0||(s.inkOwned[i]&(1L<<id))!=0?id:0;}s.cigarettes=bound(o.optInt("cigarettes"),0,MAX_CIG);s.legacyClothes=o.optBoolean("legacyClothes",!s.name.isEmpty());for(int i=0;i<4;i++){s.purchased[i]=o.optLong("owned"+i)&((1L<<(itemCount(i)+1))-1);int id=bound(o.optInt("gear"+i),0,itemCount(i));s.equipped[i]=id==0||(s.purchased[i]&(1L<<id))!=0?id:0;}s.hero=bound(o.optInt("hero"),0,1);s.xp=bound(o.optInt("xp"),0,10000000);s.respect=bound(o.optInt("respect"),0,10000000);s.strength=bound(o.optInt("strength",10),10,10000);
                s.energy=bound(o.optInt("energy",100),0,100);s.health=bound(o.optInt("health",100),0,100);s.room=bound(o.optInt("room"),0,ROOM.length-1);s.unlockedRoom=bound(o.optInt("unlockedRoom",s.room),s.room,ROOM.length-1);s.cans=bound(o.optInt("cans"),0,MAX_CANS);s.boughtOutfit=o.optBoolean("boughtOutfit");s.outfit=s.boughtOutfit?bound(o.optInt("outfit"),0,1):0;if(!o.has("legacyClothes")&&!s.name.isEmpty()){s.legacyClothes=false;int oldId=s.outfit==1?4:1;for(int slot:new int[]{0,2,3}){s.equipped[slot]=oldId;s.purchased[slot]|=1L<<oldId;}}
                s.boughtTattoo=o.optBoolean("boughtTattoo");s.tattoo=s.boughtTattoo&&o.optBoolean("tattoo");s.radio=o.optBoolean("radio");s.handOwned=(o.optInt("handOwned",1)&15)|1;s.hand=bound(o.optInt("hand",1),0,4);if(s.hand>0&&(s.handOwned&(1<<(s.hand-1)))==0)s.hand=1;
                s.dailyCount=bound(o.optInt("dailyCount"),0,1000000);s.day=o.optInt("day");s.claimedDay=o.optInt("claimedDay");s.cleared=bound(o.optInt("cleared"),0,BOSS.length);
                s.bossHp=s.cleared==BOSS.length?0:(o.optInt("bossHp")<=0?BOSS_HP[s.cleared]:bound(o.optInt("bossHp"),1,BOSS_HP[s.cleared]));s.totalTasks=bound(o.optInt("totalTasks"),0,10000000);
                long now=System.currentTimeMillis();s.energyAt=o.optLong("energyAt",now);s.healthAt=o.optLong("healthAt",now);s.trainAt=Math.max(0,o.optLong("trainAt"));s.workAt=Math.max(0,o.optLong("workAt"));s.cleanAt=Math.max(0,o.optLong("cleanAt"));
            }catch(Exception ignored){}
            return s;
        }
        void regenerate(long now,int today){
            if(day!=today){day=today;dailyCount=0;}
            if(energyAt<0||energyAt>now)energyAt=now;
            if(healthAt<0||healthAt>now)healthAt=now;
            if(energy<100){long n=(now-energyAt)/E_PERIOD;if(n>0){energy=(int)Math.min(100,energy+n*5);energyAt=energy==100?now:energyAt+n*E_PERIOD;}}
            if(health<100){long n=(now-healthAt)/H_PERIOD;if(n>0){health=(int)Math.min(100,health+n*5);healthAt=health==100?now:healthAt+n*H_PERIOD;}}
        }
        boolean spendEnergy(int n,long now){if(energy<n)return false;if(energy==100)energyAt=now;energy-=n;return true;}
        void loseHealth(int n,long now){if(health==100)healthAt=now;health=Math.max(0,health-n);}
        void task(int exp,int rep){xp=Math.min(10000000,xp+exp);respect=Math.min(10000000,respect+rep);dailyCount++;totalTasks++;cigarettes=Math.min(MAX_CIG,cigarettes+2);}
    }

    private static int today(){Calendar c=Calendar.getInstance();return c.get(Calendar.YEAR)*1000+c.get(Calendar.DAY_OF_YEAR);}
    private void refreshState(){State n=state.copy();n.regenerate(System.currentTimeMillis(),today());if(!n.json().toString().equals(state.json().toString()))persist(n,0,null);}
    /** Save game state, wallet and transaction history in one preferences transaction. */
    private boolean persist(State n,long rubDelta,String reason){
        double before=a.balance;double after=before+rubDelta;
        if(!Double.isFinite(before)||!Double.isFinite(after)||after<0||(rubDelta<0&&(before<-rubDelta||after>=before))||(rubDelta>0&&after<=before)){toast("Недостаточно средств или недопустимый баланс");return false;}
        ArrayList<String> history=new ArrayList<>(a.history);
        if(rubDelta!=0&&reason!=null)history.add(0,"Жухлая Тюряга · "+reason+" · "+(rubDelta>0?"+":"−")+a.rub(Math.abs(rubDelta)));
        SharedPreferences.Editor editor=prefs.edit().putString(KEY,n.json().toString());
        if(rubDelta!=0)editor.putLong("balanceBits",Double.doubleToLongBits(after)).putString("history",String.join("\n",history));
        if(!editor.commit()){toast("Не удалось сохранить прогресс");return false;}
        state=n;
        if(rubDelta!=0){a.balance=after;a.history.clear();a.history.addAll(history);}
        return true;
    }
    private void open(){
        dialog.setCancelable(true);dialog.setCanceledOnTouchOutside(false);dialog.setOnDismissListener(d->{closed=true;timer.removeCallbacks(tick);heroes=null;rooms=null;rooms2=null;rooms3=null;cellArt=null;wardrobeArt=null;dealerArt=null; motionArt=null;stoolArt=null;tvArt=null;tattooArtistArt=null;tattooFlashArt=null;poor2Art=null;shoeArt=null;if(!a.isFinishing()&&!a.isDestroyed())a.show("Сайты");});
        if(state.name.isEmpty())createHero();else{refreshState();render(false);}
        dialog.show();timer.post(tick);Window w=dialog.getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawableResource(android.R.color.transparent);w.setStatusBarColor(BG);w.setNavigationBarColor(BG);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);}
    }
    private int dp(int n){return a.dp(n);}
    private void pad(View v,int l,int t,int r,int b){a.pad(v,l,t,r,b);}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));return t;}
    private GradientDrawable shape(int color,int r){return a.shape(color,r);}
    private GradientDrawable box(int c1,int c2,int radius,int border){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void gap(LinearLayout l,int n){l.addView(new View(a),new LinearLayout.LayoutParams(1,dp(n)));}
    private void toast(String s){if(!closed)Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
    private TextView button(LinearLayout l,String label,boolean primary,Runnable action){TextView v=text(label,15,primary?BG:PAPER,true);v.setGravity(Gravity.CENTER);pad(v,10,13,10,13);v.setBackground(box(primary?0xffe9c07d:0xff354346,primary?0xffb78342:0xff202d32,12,primary?0xffe8c48d:0xff526064));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);l.addView(v,lp);v.setOnClickListener(x->action.run());return v;}
    private void smallButton(LinearLayout l,String label,Runnable action){TextView b=text(label,14,ACCENT,true);b.setGravity(Gravity.CENTER);pad(b,8,7,8,7);b.setBackground(box(PANEL,BG,10,0xff556064));l.addView(b,new LinearLayout.LayoutParams(-2,-2));b.setOnClickListener(v->action.run());}
    private void closeBtn(LinearLayout l){TextView x=text("×",29,PAPER,true);x.setGravity(Gravity.CENTER);x.setContentDescription("Выйти из игры");x.setBackground(box(PANEL,BG,12,0xff526064));l.addView(x,new LinearLayout.LayoutParams(dp(42),dp(42)));x.setOnClickListener(v->dialog.dismiss());}
    private void title(LinearLayout l,String s){TextView t=text(s,21,PAPER,true);pad(t,1,12,0,9);add(l,t);}
    private LinearLayout card(LinearLayout host){LinearLayout c=col();pad(c,14,13,14,14);c.setBackground(box(0xff293638,0xff1a2529,15,0xff445257));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);host.addView(c,lp);return c;}
    private void pageHeader(LinearLayout l,String a1,String b){add(l,text(a1,19,PAPER,true));gap(l,4);add(l,text(b,13,MUTED,false));}

    private void createHero(){
        LinearLayout root=col();root.setBackgroundColor(BG);pad(root,16,12,16,12);LinearLayout top=row();TextView brand=text("ЖУХЛАЯ ТЮРЯГА",22,ACCENT,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));closeBtn(top);add(root,top);
        ScrollView sv=new ScrollView(a);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));LinearLayout inner=col();pad(inner,0,5,0,16);sv.addView(inner);title(inner,"Выбери персонажа");add(inner,text("Создай героя и придумай ему имя.",13,MUTED,false));gap(inner,12);
        LinearLayout picks=row();picks.setGravity(Gravity.TOP);add(inner,picks);LinearLayout[] cells=new LinearLayout[2];TextView[] names=new TextView[2];
        for(int i=0;i<2;i++){final int id=i;LinearLayout c=col();pad(c,6,6,6,9);cells[i]=c;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i==0)lp.rightMargin=dp(9);picks.addView(c,lp);c.setBackground(box(PANEL,BG,14,i==selection?ACCENT:0xff465257));State sample=new State();sample.hero=i;Scene scene=new Scene(sample,true);c.addView(scene,new LinearLayout.LayoutParams(-1,dp(195)));names[i]=text(i==0?"Мужчина":"Женщина",15,PAPER,true);names[i].setGravity(Gravity.CENTER);add(c,names[i]);c.setOnClickListener(v->{selection=id;for(int z=0;z<2;z++)cells[z].setBackground(box(PANEL,BG,14,z==id?ACCENT:0xff465257));});}
        gap(inner,22);add(inner,text("Имя или прозвище",14,ACCENT,true));gap(inner,7);EditText name=new EditText(a);name.setSingleLine(true);name.setHint("Например, Жухлый");name.setHintTextColor(MUTED);name.setTextColor(PAPER);name.setTextSize(17);name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});name.setBackground(box(PANEL,BG,11,0xff526064));pad(name,12,13,12,13);add(inner,name);
        button(inner,"Начать путь",true,()->{String n=name.getText().toString().trim();if(n.length()<2){name.setError("Минимум 2 символа");return;}State next=new State();next.name=n;next.hero=selection;next.day=today();if(persist(next,0,null)){((android.view.inputmethod.InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(name.getWindowToken(),0);tab=0;render(false);}});
        dialog.setContentView(root);
    }

    private void render(boolean keepScroll){
        if(closed)return;int y=keepScroll&&scroll!=null?scroll.getScrollY():0;refreshState();
        trainButton=workButton=cleanButton=null;if(tab!=3){atlas=null;atlasIndex=-1;}healthValue=energyValue=recoveryText=null;healthBar=energyBar=null;shell=col();shell.setBackgroundColor(BG);pad(shell,10,6,10,6);header=col();
        LinearLayout top=row();LinearLayout info=col();top.addView(info,new LinearLayout.LayoutParams(0,-2,1));add(info,text("ЖУХЛАЯ ТЮРЯГА    ·    XP "+(state.xp%100)+"/100",12,ACCENT,true));TextView nm=text(state.name+"  ·  Ур. "+state.level(),25,PAPER,true);if(tab==0||tab==3){nm.setTextSize(19);nm.setText(state.name+"  ·  Ур. "+state.level()+"   /   Сила "+state.power());}nm.setMaxLines(1);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);add(info,nm);closeBtn(top);add(header,top);gap(header,8);
        LinearLayout metrics=row();metric(metrics,"ЗДОРОВЬЕ",state.health+"/100",0xffdf7e72,state.health);metric(metrics,"ЭНЕРГИЯ",state.energy+"/100",0xff83dbac,state.energy);metric(metrics,"АВТОРИТЕТ",String.valueOf(state.respect),ACCENT,-1);add(header,metrics);recoveryText=text("",11,MUTED,false);pad(recoveryText,2,4,0,3);add(header,recoveryText);gap(header,4);
        scroll=null;content=col();if(tab==0||tab==3)header.removeView(recoveryText);
        TextView amount=text(a.rub(a.balance),14,GREEN,true);
        LinearLayout wallet=row();pad(wallet,4,2,4,6);amount.setSingleLine(true);amount.setAutoSizeTextTypeUniformWithConfiguration(9,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);wallet.addView(amount,new LinearLayout.LayoutParams(0,dp(24),1));currency(wallet,true,state.cans);currency(wallet,false,state.cigarettes);wallet.setOnClickListener(v->go(4));add(header,wallet);add(shell,header);
        if(tab==0||tab==3){shell.addView(content,new LinearLayout.LayoutParams(-1,0,1));if(tab==3)bosses();else room();
        }else{
            scroll=new ScrollView(a);scroll.setFillViewport(true);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=col();pad(content,0,0,0,10);scroll.addView(content);
            if(tab==1)yard();else if(tab==2)tasks();else if(tab==5)wardrobe();else if(tab==6)tattooShop();else if(tab==7)gearCatalog();else shop();
        }
        LinearLayout nav=row();pad(nav,0,7,0,0);
        for(int i=0;i<TABS.length;i++){final int t=i;boolean active=i==tab||(i==4&&tab>=5);LinearLayout cell=col();cell.setGravity(Gravity.CENTER);cell.setBackground(box(active?0xff473325:0xff19252c,active?0xff281f1c:0xff0c141a,16,active?ACCENT:0xff293943));int color=active?0xffffce85:0xffa1b3bf;
        cell.addView(new Glyph(t,color),new LinearLayout.LayoutParams(dp(24),dp(24)));TextView v=text(TABS[i],10,color,active);v.setSingleLine(true);v.setGravity(Gravity.CENTER);pad(v,0,4,0,0);add(cell,v);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(60),1);if(i!=4)lp.rightMargin=dp(5);nav.addView(cell,lp);cell.setOnClickListener(x->go(t));}add(shell,nav);
        dialog.setContentView(shell);updateTimers();if(y>0&&scroll!=null){ScrollView sc=scroll;sc.post(()->sc.scrollTo(0,y));}
    }
    private void go(int page){if(page==3)selectedBoss=Math.min(state.cleared,BOSS.length-1);tab=page;render(false);}
    private void currency(LinearLayout wallet,boolean milk,int count){
        LinearLayout chip=row();chip.setBackground(box(0xff243139,0xff152029,11,0xff39444b));pad(chip,4,1,6,1);
        chip.setContentDescription((milk?"Сгущёнка, банок: ":"Сигареты, пачек: ")+count+". Открыть лавку");
        chip.addView(new Token(milk),new LinearLayout.LayoutParams(dp(25),dp(27)));
        TextView number=text(String.valueOf(count),13,PAPER,true);number.setSingleLine(true);number.setGravity(Gravity.CENTER);
        number.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        chip.addView(number,new LinearLayout.LayoutParams(0,dp(28),1));chip.setOnClickListener(v->go(4));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(33),.62f);lp.leftMargin=dp(5);wallet.addView(chip,lp);
    }
    private final class Token extends View{
        final boolean milk;final Paint p=new Paint(3);
        Token(boolean m){super(a);milk=m;}
        void band(Canvas c,int l,int t,int r,int b,int radius,int color){p.setColor(color);c.drawRoundRect(l,t,r,b,radius,radius,p);}
        protected void onDraw(Canvas c){
            c.scale(getWidth()/32f,getHeight()/34f);c.rotate(milk?-7:7,16,17);
            if(milk){
                band(c,5,5,27,31,4,0xffadbfcc);band(c,5,8,27,28,2,0xff1667a4);
                band(c,5,12,27,24,1,0xffd5f2ff);p.setColor(0xff15568d);c.drawCircle(16,18,6,p);
                p.setColor(0xffecfaff);c.drawOval(5,3,27,9,p);p.setColor(0xff859ead);c.drawOval(7,4,25,8,p);
            }else{
                for(int x=7;x<26;x+=5){band(c,x,x%3+2,x+4,15,1,0xfff4ebe0);band(c,x,x%3+2,x+4,7,1,0xffdc9940);}
                band(c,5,9,27,31,2,0xfff8ebd4);band(c,5,9,27,23,2,0xffa72929);band(c,6,24,26,30,1,0xff191c20);
                for(int y=25;y<30;y+=2)band(c,8,y,24,y+1,0,0xffeeebdb);
            }
            p.setTextSize(10);p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);p.setColor(Color.WHITE);c.drawText("Ж",16,milk?21:20,p);
            p.setShader(new LinearGradient(5,0,27,0,new int[]{0x55000000,0x44ffffff,0x00ffffff,0x66000000},new float[]{0,.22f,.55f,1},Shader.TileMode.CLAMP));c.drawRoundRect(5,8,27,30,2,2,p);p.setShader(null);
        }
    }
    private final class Glyph extends View{
        final Paint pen=new Paint(3);final Path path;
        Glyph(int i,int color){super(a);pen.setColor(color);pen.setStrokeWidth(1.75f);pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
        String[] paths={"M3 3H21V21H3ZM8 3V21M16 3V21M3 12H21","M2 10V14M5 6V18M8 8V16M8 12H16M16 8V16M19 6V18M22 10V14","M8 5H4V22H20V5H16M9 3H15V7H9ZM8 13L11 16L16 11","M3 5L9 11L12 3L15 11L21 5L19 17H5ZM6 21H18","M4 11V21H20V11M2 10L5 3H19L22 10Q20 14 17 10Q14 14 12 10Q9 14 7 10Q4 14 2 10M9 21V15H15V21"};
        path=androidx.core.graphics.PathParser.createPathFromPathData(paths[i]);}
        protected void onDraw(Canvas c){c.scale(getWidth()/24f,getHeight()/24f);c.drawPath(path,pen);}
    }
    private void metric(LinearLayout l,String title,String value,int color,int progress){LinearLayout c=col();pad(c,8,5,8,5);c.setBackground(box(PANEL,BG,10,0xff3b494d));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(l.getChildCount()<2)lp.rightMargin=dp(5);l.addView(c,lp);TextView label=text(title,10,MUTED,true);add(c,label);gap(c,3);TextView v=text(value,17,color,true);add(c,v);if(title.equals("ЗДОРОВЬЕ"))healthValue=v;else if(title.equals("ЭНЕРГИЯ"))energyValue=v;if(progress>=0){ProgressBar p=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);p.setMax(100);p.setProgress(progress);p.setProgressTintList(ColorStateList.valueOf(color));c.addView(p,new LinearLayout.LayoutParams(-1,dp(4)));if(title.equals("ЗДОРОВЬЕ"))healthBar=p;else if(title.equals("ЭНЕРГИЯ"))energyBar=p;}else gap(c,4);}
    private void room(){
        LinearLayout stage=col();stage.setBackground(box(PANEL,BG,21,0xff806744));stage.setClipToOutline(true);content.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        Scene scene=new Scene(state,false);stage.addView(scene,new LinearLayout.LayoutParams(-1,0,1));scene.setContentDescription("Персонаж и инвентарь");scene.setOnClickListener(v->inventory());
        LinearLayout strip=row();pad(strip,12,7,10,7);TextView roomName=text(ROOM[state.room],15,PAPER,true);roomName.setMaxLines(1);roomName.setEllipsize(android.text.TextUtils.TruncateAt.END);strip.addView(roomName,new LinearLayout.LayoutParams(0,-2,1));smallButton(strip,"Камеры ›",()->go(4));add(stage,strip);
        LinearLayout actions=row();pad(actions,0,7,0,0);add(content,actions);
        String[] labels={"Гардероб","Кольщик","Отдых"};for(int i=0;i<3;i++){final int id=i;TextView action=text(labels[i],13,i==1?BG:PAPER,true);action.setGravity(Gravity.CENTER);action.setBackground(box(i==1?0xffffd590:PANEL,i==1?0xffcd914d:BG,13,i==1?ACCENT:0xff43515a));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(43),1);if(i<2)lp.rightMargin=dp(6);actions.addView(action,lp);action.setOnClickListener(v->{if(id==2)rest();else go(id+5);});}
    }
    private void rest(){refreshState();if(state.health==100&&state.energy==100){toast("Уже всё восстановлено");return;}buy("Отдых",500,n->{n.energy=Math.min(100,n.energy+30);n.health=Math.min(100,n.health+20);n.energyAt=n.healthAt=System.currentTimeMillis();});}
    private void yard(){title(content,"Тюремный двор");LinearLayout t=card(content);pageHeader(t,"Тренировка","Сила +2 · опыт +15 · авторитет +3\nЭнергия −10 · +2 пач. · каждые 2 минуты");trainButton=button(t,"Тренироваться"+cooldown(state.trainAt),true,()->task(0));gap(content,4);LinearLayout p=card(content);pageHeader(p,"Мастерская","Опыт +20 · авторитет +5 · награда  1 800 ₽\nЭнергия −15 · +2 пач. · каждые 3 минуты");workButton=button(p,"Работать"+cooldown(state.workAt),true,()->task(1));}
    private void tasks(){title(content,"Дела на сегодня");LinearLayout d=card(content);pageHeader(d,"Ежедневное задание","Выполни 3 действия во дворе или камере.");ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(3);bar.setProgress(Math.min(3,state.dailyCount));bar.setProgressTintList(ColorStateList.valueOf(ACCENT));add(d,bar);add(d,text(Math.min(3,state.dailyCount)+"/3 · Награда 5 000 ₽, 40 XP и 10 пач.",14,ACCENT,true));button(d,state.claimedDay==state.day?"Награда получена":state.dailyCount>=3?"Забрать награду":"Продолжай выполнять дела",state.claimedDay!=state.day&&state.dailyCount>=3,()->{refreshState();if(state.claimedDay==state.day||state.dailyCount<3){toast("Награда пока недоступна");return;}State n=state.copy();n.claimedDay=n.day;n.xp=Math.min(10000000,n.xp+40);n.respect+=8;n.cigarettes=Math.min(MAX_CIG,n.cigarettes+10);if(persist(n,5000,"Ежедневное задание")){toast("Награда получена");render(true);}});
        LinearLayout clean=card(content);pageHeader(clean,"Навести порядок","Опыт +12 · авторитет +2 · награда  450 ₽\nЭнергия −8 · +2 пач. · каждые 60 секунд");cleanButton=button(clean,"Прибраться"+cooldown(state.cleanAt),true,()->task(2));button(content,"Во двор",false,()->{tab=1;render(false);});}
    private void updateTimers(){if(healthValue!=null){healthValue.setText(state.health+"/100");if(healthBar!=null)healthBar.setProgress(state.health);}if(energyValue!=null){energyValue.setText(state.energy+"/100");if(energyBar!=null)energyBar.setProgress(state.energy);}if(recoveryText!=null){String e=state.energy>=100?"полная":"+5"+cooldown(state.energyAt+E_PERIOD);String h=state.health>=100?"полное":"+5"+cooldown(state.healthAt+H_PERIOD);recoveryText.setText("Энергия: "+e+" · Здоровье: "+h);}if(trainButton!=null)trainButton.setText("Тренироваться"+cooldown(state.trainAt));if(workButton!=null)workButton.setText("Работать"+cooldown(state.workAt));if(cleanButton!=null)cleanButton.setText("Прибраться"+cooldown(state.cleanAt));}
    private String cooldown(long until){long s=(Math.max(0,until-System.currentTimeMillis())+999)/1000;return s>0?"  ·  "+(s/60)+":"+String.format(Locale.US,"%02d",s%60):"";}
    private void task(int kind){
        refreshState();long now=System.currentTimeMillis();long until=kind==0?state.trainAt:kind==1?state.workAt:state.cleanAt;if(now<until){toast("Подожди"+cooldown(until));render(true);return;}State n=state.copy();int cost=kind==0?10:kind==1?15:8;if(!n.spendEnergy(cost,now)){toast("Недостаточно энергии");return;}
        long reward=0;String reason="";if(kind==0){n.strength=Math.min(10000,n.strength+2);n.task(15,3);n.trainAt=now+120000L;reason="Тренировка";}else if(kind==1){n.task(20,5);n.workAt=now+180000L;reward=1800;reason="Работа в мастерской";}else{n.task(12,2);n.cleanAt=now+60000L;reward=450;reason="Порядок в камере";}if(persist(n,reward,reason)){toast(reward>0?"Выполнено · +"+a.rub(reward):"Сила +2");render(true);}
    }
    private int selectedBoss, atlasIndex=-1;
    private Bitmap atlas;
    private long impactAt=-10000;
    private int impactBoss=-1,impactDamage;
    private static final String[] CHAPTER={"Первый срок","Красный угол","Промзона","Подполье","Раскалённый ринг","Этап","За Полярным кругом","Северный блок","Вечная мерзлота","Цех № 10","Машинный зал","Литейная","Тяжёлый вес","Зелёное сукно","Высшая лига","Тайный совет","Последний рубеж"};
    private void pickBoss(int id){selectedBoss=Math.max(0,Math.min(BOSS.length-1,id));render(false);}
    private void chapters(){
        String[] list=new String[CHAPTER.length];
        for(int i=0;i<list.length;i++)list[i]=(i+1)+".  "+CHAPTER[i]+"   ·   "+Math.min(9,Math.max(0,state.cleared-9*i))+"/9";
        new android.app.AlertDialog.Builder(a).setTitle("Главы").setItems(list,(d,i)->pickBoss(i==state.cleared/9?state.cleared:9*i)).show();
    }
    private final class Arena extends View{
        final int id;final Paint p=new Paint(3);final Rect crop=new Rect();final RectF area=new RectF();
        Arena(int i){super(a);id=i;int sheet=i<9?0:1+(i-9)/36;
            if(sheet!=atlasIndex){atlas=decode("arena_"+sheet);atlasIndex=sheet;}
            setBackground(box(PANEL,BG,18,ACCENT));setClipToOutline(true);
        }
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();if(h<=0||w<=0)return;
            if(atlas!=null){
                int n=id<9?3:6,k=id<9?id:(id-9)%36,tw=atlas.getWidth()/n,th=atlas.getHeight()/n,x=k%n*tw,y=k/n*th;
                crop.set(x+2,y+2,x+tw-2,y+th-2);
                float side=Math.max(w,h),left=(w-side)/2,top=(h-side)*.33f;
                area.set(left,top,left+side,top+side);p.setColor(Color.WHITE);c.drawBitmap(atlas,crop,area,p);
            }
            float u=(SystemClock.uptimeMillis()-impactAt)/650f;
            if(id==impactBoss&&u<1){
                int fade=(int)(255*(1-u*u));if(u<.18f)c.drawColor(Color.argb((int)(75*(1-u/.18f)),255,175,76));
                p.setColor(Color.argb(fade,255,201,107));p.setTextSize(dp(34));p.setFakeBoldText(true);p.setTextAlign(Paint.Align.CENTER);
                p.setShadowLayer(5,0,3,Color.BLACK);c.drawText("−"+impactDamage,w*.67f,h*(.55f-u*.28f),p);p.clearShadowLayer();postInvalidateOnAnimation();
            }
        }
    }
    private void control(LinearLayout row,String label,boolean hot,Runnable task){
        TextView v=text(label,13,hot?BG:PAPER,true);v.setGravity(Gravity.CENTER);v.setBackground(box(hot?0xffffda91:PANEL,hot?0xffce914c:BG,12,hot?ACCENT:0xff455456));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(2),dp(3),dp(2),0);row.addView(v,lp);v.setOnClickListener(x->task.run());
    }
    private String tactic(int id){
        if(id%9==8)return "Главарь · усиленная ответка";
        return new String[]{"Блок · гасит неверный удар","Натиск · больнее бьёт в ответ","Выматывает · ошибка стоит 2 энергии","Рывок · опасен при низком HP"}[id%4];
    }
    private int threat(int id){return (id+state.bossHp*17+state.bossHp/7+state.bossHp/23)%3;}
    private void bosses(){
        int id=selectedBoss;boolean won=id<state.cleared,active=id==state.cleared&&state.level()>=BOSS_LEVEL[id];
        int hp=won?0:id==state.cleared?state.bossHp:BOSS_HP[id];
        LinearLayout head=row();smallButton(head,"‹",()->pickBoss(id-1));
        TextView name=text(BOSS[id]+"  ·  "+(id+1)+"/"+BOSS.length,17,PAPER,true);name.setGravity(Gravity.CENTER);head.addView(name,new LinearLayout.LayoutParams(0,-2,1));smallButton(head,"›",()->pickBoss(id+1));add(content,head);
        TextView chapter=text("Глава "+(id/9+1)+"   /   "+CHAPTER[id/9]+"   ▾",14,ACCENT,true);chapter.setGravity(Gravity.CENTER);pad(chapter,0,6,0,6);chapter.setOnClickListener(v->chapters());add(content,chapter);
        content.addView(new Arena(id),new LinearLayout.LayoutParams(-1,0,1));
        ProgressBar hpBar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);hpBar.setMax(BOSS_HP[id]);hpBar.setProgress(hp);hpBar.setProgressTintList(ColorStateList.valueOf(0xffef7559));add(content,hpBar);
        add(content,text(tactic(id),12,MUTED,false));add(content,text("HP  "+hp+" / "+BOSS_HP[id]+"    ·    "+a.rub(BOSS_PRIZE[id]),14,PAPER,true));
        LinearLayout moves=row();
        if(active){
            String[] hint={"Защищает голову · бей в корпус","Раскрылся · бей в голову","Замахнулся · контратакуй"};
            add(content,text(hint[threat(id)],13,ACCENT,true));
            if(state.health<15||state.energy<6)control(moves,"Отдохнуть за 500 ₽",true,()->rest());
            else{
                control(moves,"Корпус\n−6 энергии",false,()->fight(id,0));
                control(moves,"В голову\n−9 энергии",true,()->fight(id,1));
                control(moves,"Контратака\n−7 энергии",false,()->fight(id,2));
            }
        }else{
            add(content,text(won?"Побеждён":id>state.cleared?"Сначала победи предыдущих":"Нужен уровень "+BOSS_LEVEL[id],14,ACCENT,true));
            if(state.cleared<BOSS.length&&id!=state.cleared)control(moves,"К текущему бою",true,()->pickBoss(state.cleared));
            else control(moves,won?"К кольщику":"Во двор",true,()->go(won?6:1));
        }
        add(content,moves);
    }
    private void fight(int id,int move){
        refreshState();if(tab!=3||id!=selectedBoss||id!=state.cleared||id>=BOSS.length||state.level()<BOSS_LEVEL[id])return;
        if(state.health<15){render(false);return;}
        long now=System.currentTimeMillis();State n=state.copy();
        if(!n.spendEnergy(move==0?6:move==1?9:7,now)){toast("Не хватает энергии");return;}
        boolean good=move==threat(id);
        int damage=Math.min(n.bossHp,Math.max(1,(n.power()+n.level()*3)*(good?18:move==1?12:8)/10));
        if(!good&&id%9!=8){
            if(id%4==0)damage=Math.max(1,damage/2);
            if(id%4==2)n.spendEnergy(Math.min(2,n.energy),now);
        }
        n.bossHp-=damage;long reward=0;int packs=15+id*2;
        if(n.bossHp==0){
            reward=BOSS_PRIZE[id];n.cigarettes=Math.min(MAX_CIG,n.cigarettes+packs);n.cleared++;
            n.xp=Math.min(10000000,n.xp+Math.min(200,80+id*40));n.respect+=25+id*15;
            n.bossHp=n.cleared<BOSS.length?BOSS_HP[n.cleared]:0;
        }else n.loseHealth(good?2:6+id%7+(id%9==8?6:id%4==1?4:id%4==3&&n.bossHp<BOSS_HP[id]/2?5:0),now);
        if(!persist(n,reward,"Победа над "+BOSS[id]))return;
        impactBoss=id;impactAt=SystemClock.uptimeMillis();impactDamage=damage;render(false);
        if(reward>0){
            String prize=a.rub(reward)+"   ·   "+packs+" пач.\n"+(id<3?"Эскизы · "+unlockNames(id):"Авторитет +"+(25+id*15));
            if(id%9==8)prize+="\nГлава пройдена · +1 силы к каждой активной татуировке";android.app.AlertDialog.Builder win=new android.app.AlertDialog.Builder(a).setTitle("Победа · "+BOSS[id]).setMessage(prize).setNegativeButton("К кольщику",(d,w)->go(6));
            if(id+1<BOSS.length)win.setPositiveButton("Дальше",(d,w)->pickBoss(id+1));else win.setPositiveButton("В камеру",(d,w)->go(0));win.show();
        }
    }
    private void shop(){title(content,"Каптёрка барыги");
        LinearLayout dealer=card(content);if(dealerArt!=null){ImageView art=new ImageView(a);art.setImageBitmap(dealerArt);art.setScaleType(ImageView.ScaleType.CENTER_CROP);dealer.addView(art,new LinearLayout.LayoutParams(-1,dp(230)));gap(dealer,9);}pageHeader(dealer,"Барыга · Гром","Сигареты и сгущёнка — внутриигровые жетоны. Курение вредит вашему здоровью.");button(dealer,"Купить сигареты · "+a.rub(CIG_PRICE)+"/пач.",true,()->buyCigarettes());button(dealer,"Гардероб · обмен сигарет на вещи",false,()->{tab=5;render(false);});
        LinearLayout canShop=card(content);pageHeader(canShop,"Сгущёнка · "+state.cans+" бан.","Валюта для приобретения камер. Одна банка = "+a.rub(CAN_PRICE)+" с текущего счёта.");
        button(canShop,"Купить сгущёнку",true,()->buyCansDialog());
        LinearLayout c=card(content);pageHeader(c,"Каталог камер · "+(state.unlockedRoom+1)+"/"+ROOM.length,ROOM[state.room]+" · следующие камеры приобретаются за сгущёнку.");
        for(int i=0;i<ROOM.length;i++){final int tier=i;boolean owned=tier<=state.unlockedRoom;LinearLayout line=row();pad(line,0,9,0,5);RoomPreview preview=new RoomPreview(tier);LinearLayout.LayoutParams previewLp=new LinearLayout.LayoutParams(dp(54),dp(54));previewLp.rightMargin=dp(9);line.addView(preview,previewLp);TextView title=text(ROOM[tier],15,owned?GREEN:PAPER,true);line.addView(title,new LinearLayout.LayoutParams(0,-2,1));line.addView(text(owned?(tier==state.room?"Текущая":"Куплено"):ROOM_COST[tier-1]+" бан.",13,owned?GREEN:ACCENT,true));add(c,line);if(owned&&tier!=state.room)button(c,"Зайти в камеру",false,()->{State n=state.copy();n.room=tier;if(persist(n,0,null)){tab=0;render(false);}});else if(!owned)button(c,tier==state.unlockedRoom+1?"Приобрести":"Сначала предыдущая камера",tier==state.unlockedRoom+1,()->{if(tier!=state.unlockedRoom+1){toast("Сначала улучши предыдущий уровень");return;}buyRoom(tier);});}
        if(state.unlockedRoom==ROOM.length-1)add(c,text("Максимальный уровень камеры",14,GREEN,true));
        LinearLayout outfits=card(content);pageHeader(outfits,"Одежда и татуировки","Одежда обменивается за сигареты, бонусы суммируются.");
        button(outfits,"Открыть гардероб",false,()->{tab=5;render(false);});
        button(outfits,"Кольщик · татуировки за сигареты",false,()->{tab=6;render(false);});
        LinearLayout hand=card(content);pageHeader(hand,"Предметы в руке","Старые вещи сохранены. Покупки новых временно закрыты, пока готовится реалистичная анимация рук.");for(int i=1;i<HAND.length;i++){final int id=i;boolean owned=(state.handOwned&(1<<(id-1)))!=0;button(hand,owned?(state.hand==id?HAND[id]+" · надето":HAND[id]+" · взять"):HAND[id]+" · "+a.rub(HAND_PRICE[id]),!owned,()->{if((state.handOwned&(1<<(id-1)))!=0)hold(id);else toast("Покупка временно закрыта: готовится новая анимация");});}button(hand,"Убрать предмет",false,()->hold(0));
        LinearLayout goods=card(content);pageHeader(goods,"Предметы для камеры","Укрась комнату или пополни силы.");
        button(goods,state.radio?"Радиоприёмник установлен":"Радиоприёмник · 3 500 ₽",!state.radio,()->{if(state.radio){toast("Уже установлен");return;}buy("Радиоприёмник",3500,n->n.radio=true);});
        button(goods,"Аптечка +50 здоровья · 1 200 ₽",true,()->{if(state.health==100){toast("Здоровье уже полное");return;}buy("Аптечка",1200,n->n.health=Math.min(100,n.health+50));});
        button(goods,"Чай +50 энергии · 900 ₽",true,()->{if(state.energy==100){toast("Энергия уже полная");return;}buy("Чай",900,n->n.energy=Math.min(100,n.energy+50));});}
    private int selectedZone=0;
    static int requiredWins(int id){return (id-1)/4;}
    static String unlockNames(int boss){if(boss>=3)return "";int i=(boss+1)*4;return TAT_NAMES[i]+", "+TAT_NAMES[i+1]+", "+TAT_NAMES[i+2]+", "+TAT_NAMES[i+3];}
    private void tattooShop(){title(content,"Кольщик");LinearLayout main=card(content);if(tattooArtistArt!=null){ImageView image=new ImageView(a);image.setImageBitmap(tattooArtistArt);image.setScaleType(ImageView.ScaleType.CENTER_CROP);main.addView(image,new LinearLayout.LayoutParams(-1,dp(210)));gap(main,8);}
        pageHeader(main,"Кольщик · Мастер","Пачки: "+state.cigarettes+" · бонус татуировок +"+state.inkBonus()+" силы. За каждую главу +1 силы к каждой активной татуировке. Выбери участок тела и эскиз.");
        button(main,TAT_ZONES[selectedZone]+"  ▾",true,()->new android.app.AlertDialog.Builder(a).setTitle("Место татуировки").setSingleChoiceItems(TAT_ZONES,selectedZone,(d,w)->{selectedZone=w;d.dismiss();render(false);}).setNegativeButton("Отмена",null).show());
        if(state.ink[selectedZone]>0)button(main,"Скрыть татуировку · "+TAT_NAMES[state.ink[selectedZone]-1],false,()->{State n=state.copy();n.ink[selectedZone]=0;if(persist(n,0,null))render(true);});
        for(int i=1;i<=TAT_NAMES.length;i++){final int id=i,zone=selectedZone;LinearLayout c=card(content);LinearLayout line=row();if(tattooFlashArt!=null){View image=new TattooPreview(id);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(66),dp(66));lp.rightMargin=dp(12);line.addView(image,lp);}LinearLayout info=col();line.addView(info,new LinearLayout.LayoutParams(0,-2,1));pageHeader(info,TAT_NAMES[id-1],TAT_DESC[id-1]+" · +"+(tattooPower(id)+state.cleared/9)+" силы");add(c,line);
            boolean owned=(state.inkOwned[zone]&(1L<<id))!=0;if(!owned&&state.cleared<requiredWins(id)){button(c,"Победи босса · "+BOSS[requiredWins(id)-1],false,()->go(3));continue;}button(c,state.ink[zone]==id?"Нанесена":owned?"Показать снова":"Набить · "+tattooCost(id,zone)+" пач.",!owned,()->tattooPurchase(zone,id));}
        button(content,"Назад в каптёрку",false,()->{tab=4;render(false);});
    }
    private void tattooPurchase(int zone,int id){if(state.ink[zone]==id)return;boolean own=(state.inkOwned[zone]&(1L<<id))!=0;if(!own&&state.cleared<requiredWins(id))return;int price=tattooCost(id,zone);if(own){State n=state.copy();n.ink[zone]=id;if(persist(n,0,null))render(true);return;}if(state.cigarettes<price){toast("Не хватает "+(price-state.cigarettes)+" пач.");return;}new android.app.AlertDialog.Builder(a).setTitle(TAT_NAMES[id-1]+" · "+TAT_ZONES[zone]).setMessage(TAT_DESC[id-1]+"\nСтоимость: "+price+" пач. · +"+(tattooPower(id)+state.cleared/9)+" силы").setNegativeButton("Отмена",null).setPositiveButton("Набить",(d,w)->{if(closed||state.cigarettes<price)return;State n=state.copy();if((n.inkOwned[zone]&(1L<<id))==0){n.cigarettes-=price;n.inkOwned[zone]|=1L<<id;}n.ink[zone]=id;if(persist(n,0,null))render(true);}).show();}
    private final class TattooPreview extends View{final int id;final Paint paint=new Paint(3);TattooPreview(int id){super(a);this.id=id;setBackground(box(0xffc7b9a1,0xffa99982,8,0xff817665));}protected void onDraw(Canvas c){if(tattooFlashArt==null)return;int w=tattooFlashArt.getWidth()/4,h=tattooFlashArt.getHeight()/4,k=id-1;Rect src=new Rect(k%4*w,k/4*h,(k%4+1)*w,(k/4+1)*h);c.drawBitmap(tattooFlashArt,src,new RectF(3,3,getWidth()-3,getHeight()-3),paint);}}
    private void wardrobe(){
        title(content,"Гардероб");LinearLayout preview=card(content);Scene picture=new Scene(state,true);preview.addView(picture,new LinearLayout.LayoutParams(-1,dp(255)));pageHeader(preview,"Сила "+state.power()+" · бонус +"+state.gearBonus(),"Баланс: "+state.cigarettes+" пач. · Каждая надетая вещь увеличивает силу.");
        button(preview,"Купить сигареты у барыги",false,()->{tab=4;render(false);});
        for(int slot=0;slot<4;slot++){final int cat=slot;LinearLayout c=card(content);pageHeader(c,CATEGORIES[cat],itemName(cat,state.equipped[cat],state.hero)+" · +"+itemBonus(cat,state.equipped[cat])+" силы");
            button(c,"Выбрать / обменять",true,()->chooseGear(cat));
            if(state.equipped[cat]!=0||state.legacyClothes)button(c,"Снять",false,()->setGear(cat,0));
        }
        button(content,"Назад в каптёрку",false,()->{tab=4;render(false);});
    }
    private int selectedGear=0;
    private void chooseGear(int slot){selectedGear=slot;tab=7;render(false);}
    private void gearCatalog(){int slot=selectedGear;title(content,CATEGORIES[slot]);button(content,"‹ Гардероб",false,()->{tab=5;render(false);});gap(content,8);
        for(int i=1;i<=itemCount(slot);i++){final int id=i;LinearLayout c=card(content);LinearLayout line=row();View photo=new GearPreview(slot,id,state.hero);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(82),dp(73));lp.rightMargin=dp(12);line.addView(photo,lp);LinearLayout info=col();line.addView(info,new LinearLayout.LayoutParams(0,-2,1));pageHeader(info,itemName(slot,id,state.hero),"+ "+itemBonus(slot,id)+" силы · "+itemCost(slot,id)+" пач.");add(c,line);boolean own=(state.purchased[slot]&(1L<<id))!=0;button(c,state.equipped[slot]==id?"Надето":own?"Надеть":"Обменять",!own,()->purchaseGear(slot,id));}
    }
    private void purchaseGear(int slot,int id){if(id==0||(state.purchased[slot]&(1L<<id))!=0){setGear(slot,id);return;}int price=itemCost(slot,id);if(state.cigarettes<price){toast("Не хватает "+(price-state.cigarettes)+" пач.");return;}new android.app.AlertDialog.Builder(a).setTitle(itemName(slot,id,state.hero)).setMessage("Обменять "+price+" пач. на вещь? Бонус силы +"+itemBonus(slot,id)).setNegativeButton("Отмена",null).setPositiveButton("Обменять",(q,w)->{if(closed||state.cigarettes<price)return;State n=state.copy();if((n.purchased[slot]&(1L<<id))==0){n.cigarettes-=price;n.purchased[slot]|=1L<<id;}n.equipped[slot]=id;n.legacyClothes=false;if(persist(n,0,null)){toast("Вещь надета");render(true);}}).show();}
    private final class GearPreview extends View{final int slot,id,hero;final Paint paint=new Paint(3);GearPreview(int slot,int id,int hero){super(a);this.slot=slot;this.id=id;this.hero=hero;setBackground(box(0xff4b524f,0xff29332f,9,0xff65726a));}protected void onDraw(Canvas c){Bitmap art=slot==0?shoeArt:wardrobeArt;if(art==null)return;Rect src;if(slot==0){int w=art.getWidth()/4,h=art.getHeight()/4,k=id-1;src=new Rect(k%4*w,k/4*h,(k%4+1)*w,(k/4+1)*h);}else{int w=art.getWidth()/4,h=art.getHeight()/2,col=slot==1?0:id>BRANDS.length?1:itemCost(slot,id)>=30?3:2;float top=slot==1?.35f:slot==2?.48f:.19f,bottom=slot==1?.65f:slot==2?.92f:.49f;src=new Rect(col*w+w/5,hero*h+(int)(h*top),(col+1)*w-w/5,hero*h+(int)(h*bottom));}c.drawBitmap(art,src,new RectF(3,3,getWidth()-3,getHeight()-3),paint);}}
    private void setGear(int slot,int id){if(id!=0&&(state.purchased[slot]&(1L<<id))==0)return;State n=state.copy();n.equipped[slot]=id;n.legacyClothes=false;if(persist(n,0,null))render(true);}
    private void buyCigarettes(){LinearLayout wrap=col();pad(wrap,16,10,16,16);add(wrap,text("Цена пачки: "+a.rub(CIG_PRICE)+" · только игровые рубли",14,BG,true));add(wrap,text("Курение вредит вашему здоровью.",13,BG,false));EditText input=new EditText(a);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});input.setText("10");add(wrap,input);TextView total=text("К оплате: "+a.rub(10L*CIG_PRICE),15,BG,true);add(wrap,total);input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence t,int a,int b,int c){}public void onTextChanged(CharSequence t,int a,int b,int c){try{total.setText("К оплате: "+PrisonGame.this.a.rub(Long.parseLong(t.toString())*CIG_PRICE));}catch(Exception e){total.setText("Укажи количество");}}public void afterTextChanged(android.text.Editable e){}});
        android.app.AlertDialog d=new android.app.AlertDialog.Builder(a).setTitle("Жухлые сигареты").setView(wrap).setNegativeButton("Отмена",null).setPositiveButton("Купить",null).create();d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{try{int count=Integer.parseInt(input.getText().toString());if(closed||count<=0||count>MAX_CIG-state.cigarettes){input.setError("Проверь количество");return;}long price=(long)count*CIG_PRICE;if(a.balance<price||!Double.isFinite(a.balance)){input.setError("Недостаточно рублей");return;}State n=state.copy();n.cigarettes+=count;if(persist(n,-price,"Игровые сигареты ×"+count)){d.dismiss();render(true);}}catch(Exception e){input.setError("Введи целое число");}}));d.show();}
    private void buyRoom(int tier){
        if(tier!=state.unlockedRoom+1||tier>=ROOM.length)return;int price=ROOM_COST[tier-1];
        if(state.cans<price){toast("Не хватает "+(price-state.cans)+" банок сгущёнки");buyCansDialog();return;}
        new android.app.AlertDialog.Builder(a).setTitle(ROOM[tier]).setMessage("Приобрести камеру за "+price+" банок сгущёнки?").setNegativeButton("Отмена",null).setPositiveButton("Купить",(d,w)->{if(closed||tier!=state.unlockedRoom+1||state.cans<price)return;State n=state.copy();n.cans-=price;n.room=tier;n.unlockedRoom=tier;if(persist(n,0,null)){toast("Новая камера открыта!");tab=0;render(false);}}).show();
    }
    private void buyCansDialog(){
        LinearLayout wrap=col();pad(wrap,16,10,16,16);add(wrap,text("Цена банки: "+a.rub(CAN_PRICE),15,BG,true));gap(wrap,5);add(wrap,text("Доступно на текущем счёте: "+a.rub(a.balance),14,BG,false));gap(wrap,10);
        EditText quantity=new EditText(a);quantity.setSingleLine(true);quantity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);quantity.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});quantity.setHint("Количество банок");quantity.setText("10");add(wrap,quantity);
        LinearLayout choices=row();for(int count:new int[]{10,50,100,500}){final int n=count;TextView v=text(String.valueOf(n),14,ACCENT,true);v.setGravity(Gravity.CENTER);pad(v,3,8,3,8);v.setBackground(shape(PANEL,8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.rightMargin=dp(4);choices.addView(v,lp);v.setOnClickListener(x->quantity.setText(String.valueOf(n)));}gap(wrap,6);add(wrap,choices);gap(wrap,10);TextView total=text("К оплате: "+a.rub(10L*CAN_PRICE),15,BG,true);add(wrap,total);
        quantity.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence t,int st,int c,int af){}public void onTextChanged(CharSequence t,int st,int before,int count){try{long n=Long.parseLong(t.toString());total.setText("К оплате: "+a.rub(n*CAN_PRICE));}catch(Exception e){total.setText("Укажи количество");}}public void afterTextChanged(android.text.Editable e){}});
        android.app.AlertDialog d=new android.app.AlertDialog.Builder(a).setTitle("Купить сгущёнку").setView(wrap).setNegativeButton("Отмена",null).setPositiveButton("Купить",null).create();d.setOnShowListener(x->d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(closed){d.dismiss();return;}try{int count=Integer.parseInt(quantity.getText().toString());if(count<=0||count>MAX_CANS-state.cans){quantity.setError("Проверь количество");return;}long price=(long)count*CAN_PRICE;if(a.balance<price||!Double.isFinite(a.balance)){quantity.setError("Недостаточно рублей на счёте");return;}State n=state.copy();n.cans+=count;if(persist(n,-price,"Покупка сгущёнки ×"+count)){d.dismiss();toast("Получено "+count+" банок");render(true);}}catch(Exception e){quantity.setError("Введи целое число");}}));d.show();
    }
    interface Edit { void apply(State n); }
    private void buy(String label,int price,Edit edit){
        if(!Double.isFinite(a.balance)||a.balance<price){toast("На текущем счёте не хватает средств");return;}
        new android.app.AlertDialog.Builder(a).setTitle(label).setMessage("Списать "+a.rub(price)+" с виртуального текущего счёта?").setNegativeButton("Отмена",null).setPositiveButton("Купить",(d,w)->{if(closed)return;State n=state.copy();edit.apply(n);if(persist(n,-price,label)){toast("Куплено: "+label);render(true);}}).show();
    }
    private void equip(int clothes,boolean tattoo){State n=state.copy();n.outfit=n.boughtOutfit?clothes:0;n.tattoo=n.boughtTattoo&&tattoo;if(persist(n,0,null))render(true);}
    private void hold(int id){if(id<0||id>=HAND.length||id>0&&(state.handOwned&(1<<(id-1)))==0)return;State n=state.copy();n.hand=id;if(persist(n,0,null))render(true);}
    private void handPicker(){ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<HAND.length;i++)if(i==0||(state.handOwned&(1<<(i-1)))!=0){ids.add(i);labels.add((state.hand==i?"✓  ":"")+HAND[i]);}new android.app.AlertDialog.Builder(a).setTitle("Что держать в руке").setItems(labels.toArray(new String[0]),(d,w)->hold(ids.get(w))).setNegativeButton("Закрыть",null).setPositiveButton("В лавку",(d,w)->{tab=4;render(false);}).show();}
    private void inventory(){LinearLayout items=col();pad(items,15,10,15,15);add(items,text("Сигареты: "+state.cigarettes+" пач.",16,BG,true));for(int i=0;i<4;i++)add(items,text(itemName(i,state.equipped[i],state.hero),14,BG,false));add(items,text("Бордовый жилет: "+(state.boughtOutfit?"есть":"не куплен"),15,BG,false));add(items,text("Татуировки · +"+state.inkBonus()+" силы",15,BG,false));add(items,text("Опыт "+state.xp+" · Задания "+state.totalTasks+" · Боссы "+state.cleared+"/"+BOSS.length,14,BG,false));add(items,text("Радиоприёмник: "+(state.radio?"установлен":"не куплен"),15,BG,false));add(items,text("В правой руке: "+HAND[state.hand],15,BG,true));for(int i=1;i<HAND.length;i++)if((state.handOwned&(1<<(i-1)))!=0)add(items,text("• "+HAND[i],14,BG,false));new android.app.AlertDialog.Builder(a).setTitle("Инвентарь").setView(items).setNegativeButton("Закрыть",null).setPositiveButton("Открыть лавку",(d,w)->{tab=4;render(false);}).show();}

    private Bitmap cellArt;
    static final class Badge extends ImageView {
        Badge(android.content.Context ctx){super(ctx);setImageResource(R.drawable.prison_cover);setScaleType(ScaleType.CENTER_CROP);GradientDrawable bg=new GradientDrawable();bg.setColor(0xff102024);bg.setCornerRadius(18*getResources().getDisplayMetrics().density);setBackground(bg);setClipToOutline(true);}
    }
    private final class RoomPreview extends View {
        final int tier;final Paint p=new Paint(3);RoomPreview(int tier){super(a);this.tier=tier;}
        @Override protected void onDraw(Canvas c){if(tier==0&&cellArt!=null){c.drawBitmap(cellArt,null,new RectF(0,0,getWidth(),getHeight()),p);return;}Bitmap anim=tier==1?poor2Art:tier==9?tvArt:motionArt;int ri=tier==0?0:tier==8?1:tier==10?2:tier==11?3:-1;if(anim!=null&&(tier==1||tier==9||ri>=0)){int n=tier==1||tier==9?2:4;int w=anim.getWidth()/n,h=anim.getHeight()/n;int row=ri<0?0:ri;c.drawBitmap(anim,new Rect(0,row*h,w,(row+1)*h),new RectF(0,0,getWidth(),getHeight()),p);return;}Bitmap art=tier>=8&&rooms3!=null?rooms3:tier>=4&&rooms2!=null?rooms2:rooms;if(art==null)return;int w=art.getWidth()/2,h=art.getHeight()/2,i=tier%4;Rect src=new Rect(i%2*w+2,i/2*h+2,(i%2+1)*w-2,(i/2+1)*h-2);p.setFilterBitmap(true);c.drawBitmap(art,src,new RectF(0,0,getWidth(),getHeight()),p);}
    }

    /** Hand-rendered, original layered cell illustration and optional painted character atlas. */
    private final class Scene extends View {
        float tapX=.5f;final State s; final boolean selectionOnly; final Paint p=new Paint(3);final Rect src=new Rect();final RectF dst=new RectF();final java.util.Random rnd=new java.util.Random(27);
        Scene(State s,boolean sel){super(a);this.s=s;selectionOnly=sel;}
        @Override public boolean onTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_UP&&getWidth()>0)tapX=e.getX()/getWidth();return super.onTouchEvent(e);}
        void fill(int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
        void grad(float x1,float y1,float x2,float y2,int c1,int c2){p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(x1,y1,x2,y2,c1,c2,Shader.TileMode.CLAMP));}
        void rect(Canvas c,float x,float y,float w,float h,float r,int color){fill(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
        void oval(Canvas c,float x,float y,float w,float h,int color){fill(color);c.drawOval(x,y,x+w,y+h,p);}
        void line(Canvas c,float x1,float y1,float x2,float y2,float stroke,int color){fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x1,y1,x2,y2,p);p.setStyle(Paint.Style.FILL);}
        void poly(Canvas c,int color,float... q){fill(color);Path path=new Path();path.moveTo(q[0],q[1]);for(int i=2;i<q.length;i+=2)path.lineTo(q[i],q[i+1]);path.close();c.drawPath(path,p);}
        final long started=SystemClock.uptimeMillis();
        final RectF heroDest=new RectF();
        void frame(Canvas c,Bitmap b,int n,int index,int alpha){
            int w=b.getWidth()/n,h=b.getHeight()/n,x=index%n*w,y=index/n*h;
            src.set(x+2,y+2,x+w-2,y+h-2);
            fill(Color.WHITE);p.setFilterBitmap(true);p.setAlpha(alpha);c.drawBitmap(b,src,dst,p);p.setAlpha(255);
        }
        void backdrop(Canvas c,float w,float h,float t){
            int room=s.room,n=2,index=room%4;
            Bitmap b=room>=8?rooms3:room>=4?rooms2:rooms;
            boolean motion=false;
            if(room==0&&cellArt!=null){b=cellArt;n=1;}
            else if(room==1&&poor2Art!=null){b=poor2Art;motion=true;}
            else if(room==9&&tvArt!=null){b=tvArt;motion=true;}
            else if(motionArt!=null&&(room==8||room==10||room==11)){b=motionArt;n=4;index=room==8?4:room==10?8:12;motion=room!=10;}
            if(b==null)return;
            float ratio=(float)b.getWidth()/b.getHeight(),bw=Math.max(w,ratio*h),bh=bw/ratio;
            float left=(w-bw)*(room>=9?.93f:room==8?.1f:.5f),y=(h-bh)*.54f;
            dst.set(left,y,left+bw,y+bh);
            if(motion){
                float phase=t/(room==9?2.6f:.83f);
                int i=(int)phase;float u=phase-i;
                if(room==9)u=Math.max(0,(u-.86f)/.14f);
                u=u*u*(3-2*u);
                int base=n==2?0:index;
                frame(c,b,n,base+i%4,255);
                if(u>0)frame(c,b,n,base+(i+1)%4,Math.round(255*u));
            }else frame(c,b,n,index,255);
            if(s.radio&&room<8){
                c.save();c.translate(w*.83f,h*.43f);c.scale(w/440,w/440);
                line(c,32,1,40,-22,1.3f,0xffaeb9a3);
                rect(c,0,0,48,23,3,0xff292e2d);rect(c,3,3,27,16,2,0xff161e20);
                for(int i=0;i<4;i++)line(c,6,6+i*3,27,6+i*3,1,0xff7c8278);
                oval(c,34,7,9,9,0xffaea994);oval(c,40,3,3,3,0xffffa357);c.restore();
            }
            if(room==0){
                float x=left+bw*.838f,fall=(t*.61f)%1;
                if(fall<.45f){float yy=y+bh*(.406f+2.03f*fall*fall);oval(c,x,yy,w*.005f,h*.012f,0x99c3deec);}
                else{float progress=(fall-.45f)/.55f,r=w*.046f*progress;fill(Color.argb((int)(95*(1-progress)),190,222,230));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w*.002f);c.drawOval(x-r,y+bh*.817f-r*.22f,x+r,y+bh*.817f+r*.22f,p);}
            }
            for(int i=0;i<32;i++){
                float x=(i*.618f+t*.01f)%1,y1=(i*.379f+t*.023f)%1;
                fill(Color.argb((int)(40+38*Math.sin(t*1.7+i)),255,224,167));
                c.drawCircle(x*w,y1*h,w*(.001f+.00045f*(i%4)),p);
            }
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            c.drawColor(BG);float t=(SystemClock.uptimeMillis()-started)*.001f;
            if(!selectionOnly)backdrop(c,w,h,t);
            float side=Math.min(h*.95f,w*1.35f),cx=w*(selectionOnly?.5f:s.room>=9?.425f:s.room==8?.57f:.5f),floor=h*.975f;
            heroDest.set(cx-side*.5f,floor-side,cx+side*.5f,floor);
            oval(c,cx-side*.36f,floor-side*.104f,side*.72f,side*.116f,0x70000000);
            if(!selectionOnly&&stoolArt!=null){fill(Color.WHITE);p.setFilterBitmap(true);dst.set(cx-side*.29f,floor-side*.41f,cx+side*.29f,floor-side*.015f);c.drawBitmap(stoolArt,null,dst,p);}
            if(wardrobeArt!=null){drawWardrobe(c,heroDest);drawInk(c,heroDest);}
            else if(heroes!=null){dst.set(heroDest);frame(c,heroes,2,s.hero*2+s.outfit,255);}
            if(!selectionOnly&&isShown())postInvalidateOnAnimation();
        }
        private void drawWardrobe(Canvas c,RectF d){
            int w=wardrobeArt.getWidth()/4,h=wardrobeArt.getHeight()/2,sy=s.hero*h;
            int top=s.legacyClothes&&s.equipped[3]==0?(s.outfit==1?3:2):s.equipped[3]==0?0:s.equipped[3]>BRANDS.length?1:itemCost(3,s.equipped[3])>=30?3:2;
            int bottom=s.legacyClothes&&s.equipped[2]==0?(s.outfit==1?3:2):s.equipped[2]==0?0:s.equipped[2]>BRANDS.length?1:itemCost(2,s.equipped[2])>=30?3:2;
            int feet=s.legacyClothes&&s.equipped[0]==0?2:s.equipped[0]==0?0:itemCost(0,s.equipped[0])>=30?3:2;
            float split=.475f,foot=.90f;
            drawWardrobeStrip(c,d,top,0,split,w,h,sy);drawWardrobeStrip(c,d,bottom,split,foot,w,h,sy);drawWardrobeStrip(c,d,feet,foot,1,w,h,sy);
        }
        private void drawWardrobeStrip(Canvas c,RectF d,int col,float from,float to,int w,int h,int sy){fill(Color.WHITE);p.setFilterBitmap(true);int x=col*w;Rect source=new Rect(x,sy+Math.round(h*from),x+w,sy+Math.round(h*to));RectF target=new RectF(d.left,d.top+d.height()*from,d.right,d.top+d.height()*to);c.drawBitmap(wardrobeArt,source,target,p);}
        private void drawInk(Canvas c,RectF d){if(tattooFlashArt==null)return;float[][] pos={{.64f,.455f},{.36f,.455f},{.71f,.30f},{.29f,.30f},{.50f,.34f},{.75f,.76f},{.25f,.76f}};int w=tattooFlashArt.getWidth()/4,h=tattooFlashArt.getHeight()/4;
            for(int i=0;i<pos.length;i++){int id=s.ink[i];if(id==0)continue;boolean topCovered=s.legacyClothes||s.equipped[3]>0,shorts=!s.legacyClothes&&(s.equipped[2]==0||s.equipped[2]>BRANDS.length);if(i==4&&(topCovered||s.hero==1)||i>=5&&!shorts||i>=2&&i<=3&&topCovered&&s.equipped[3]<=BRANDS.length)continue;
                int k=id-1;float x=d.left+d.width()*pos[i][0],y=d.top+d.height()*pos[i][1],r=i==4?d.width()*.071f:d.width()*.040f;fill(Color.WHITE);p.setAlpha(175);p.setFilterBitmap(true);c.save();c.rotate(i==0?-20:i==1?20:0,x,y);c.drawBitmap(tattooFlashArt,new Rect(k%4*w,k/4*h,(k%4+1)*w,(k/4+1)*h),new RectF(x-r,y-r,x+r,y+r),p);c.restore();p.setAlpha(255);}
        }
        private void drawPerson(Canvas c){
            int skin=s.hero==0?0xffc28c65:0xffad795a, lightSkin=s.hero==0?0xffe8bc92:0xffd8ab85, shade=0xff704a38;
            // original character rendered from layered contours, not a copied character
            int shirt=s.outfit==1?0xff783244:s.hero==0?0xff454a47:0xff314c60, pants=s.outfit==1?0xff242929:s.hero==0?0xff796d52:0xff59636a;
            oval(c,173,93,94,117,0xff182427);
            if(s.hero==1){oval(c,188,42,63,92,0xff242029);oval(c,241,73,10,77,0xff31272a);}
            poly(c,shade,207,112,233,112,235,139,205,139);
            grad(190,130,257,209,shirt,0xff202b31);Path torso=new Path();torso.moveTo(196,125);torso.quadTo(220,143,244,125);torso.quadTo(263,134,265,157);torso.lineTo(252,207);torso.quadTo(220,218,188,207);torso.lineTo(176,157);torso.quadTo(179,135,196,125);torso.close();c.drawPath(torso,p);
            line(c,191,144,177,171,18,shirt);line(c,249,144,263,171,18,shirt);
            line(c,177,171,162,210,17,shade);line(c,263,171,278,210,17,shade);line(c,177,170,162,209,13,skin);line(c,263,170,278,209,13,skin);
            poly(c,pants,189,200,250,200,284,239,265,255,225,231,215,231,174,255,156,240);line(c,170,238,156,283,24,0xff313c3d);line(c,269,238,284,283,24,0xff313c3d);line(c,170,236,156,281,18,pants);line(c,269,236,284,281,18,pants);
            oval(c,139,274,32,21,0xff1b2225);oval(c,272,274,34,21,0xff1b2225);line(c,143,290,169,290,3,0xff918a7a);line(c,276,290,303,290,3,0xff918a7a);
            oval(c,151,202,25,14,lightSkin);oval(c,266,202,25,14,lightSkin);
            oval(c,186,74,13,22,skin);oval(c,241,74,13,22,skin);
            grad(194,50,250,110,lightSkin,skin);c.drawRoundRect(195,51,245,119,22,22,p);
            if(s.hero==0){poly(c,0xff2d2b29,193,78,194,55,203,44,226,43,241,49,248,62,244,74,237,59,209,58,199,76);poly(c,0x663b302c,202,100,213,111,227,111,239,99,235,116,220,122,207,116);}
            else{poly(c,0xff30262b,192,83,190,63,197,47,212,38,230,41,247,53,250,82,243,79,238,60,225,53,210,58,200,80);line(c,245,77,249,122,9,0xff30262b);}
            line(c,203,79,214,77,2.4f,0xff4b3631);line(c,226,77,237,79,2.4f,0xff4b3631);
            oval(c,205,81,9,5,0xffeee1d1);oval(c,227,81,9,5,0xffeee1d1);oval(c,209,81,4,5,0xff394142);oval(c,230,81,4,5,0xff394142);line(c,221,84,219,94,2,shade);line(c,217,96,222,96,1.5f,shade);line(c,213,104,227,104,2,0xff774a45);
            if(s.tattoo){fill(0xff26373a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(168,196,5,p);c.drawCircle(168,196,2,p);c.drawCircle(271,191,4,p);p.setStyle(Paint.Style.FILL);}
        }
    }
}
