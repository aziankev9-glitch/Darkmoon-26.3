package ru.zhukhly.bank;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.speech.tts.TextToSpeech;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/** Demo container game. All bets, valuations and prizes are virtual. */
public final class ContainersGame {
    private static final long MIN_BET = 900_000L;
    private static final long MAX_BET = 100_000_000L;
    private static final long BET_STEP = 100_000L;
    private static final String PREFS = "zhukhly_containers";
    private static final String INVENTORY_KEY = "garage_items";
    private static final int BG = 0xff070b12;
    private static final int PANEL = 0xff111c2a;
    private static final int WHITE = 0xfff5f7fb;
    private static final int MUTED = 0xffa4b2c2;
    private static final int GOLD = 0xffffd77b;
    private static final int CYAN = 0xff77e8f3;
    private static final Random RNG = new Random();
    private static MediaPlayer openingPlayer;

    public interface Wallet {
        double balance();
        boolean charge(double amount);
        void credit(double amount);
    }

    private static final class Model {
        final String id, name, asset, tier, category;
        final long price;
        final int yearMin, yearMax, kmMin, kmMax;
        final boolean scooter, farEast;
        final String defaultTuning, defaultVinyl;
        Model(String id,String name,String asset,long price,String tier,int yearMin,int yearMax,int kmMin,int kmMax,boolean scooter,boolean farEast){
            this(id,name,asset,price,tier,scooter?"ЭЛЕКТРОСАМОКАТ":"АВТОМОБИЛЬ",yearMin,yearMax,kmMin,kmMax,scooter,farEast,"","");
        }
        Model(String id,String name,String asset,long price,String tier,String category,int yearMin,int yearMax,int kmMin,int kmMax,boolean scooter,boolean farEast){
            this(id,name,asset,price,tier,category,yearMin,yearMax,kmMin,kmMax,scooter,farEast,"","");
        }
        Model(String id,String name,String asset,long price,String tier,String category,int yearMin,int yearMax,int kmMin,int kmMax,boolean scooter,boolean farEast,String defaultTuning,String defaultVinyl){
            this.id=id;this.name=name;this.asset=asset;this.price=price;this.tier=tier;this.category=category;this.yearMin=yearMin;this.yearMax=yearMax;this.kmMin=kmMin;this.kmMax=kmMax;this.scooter=scooter;this.farEast=farEast;this.defaultTuning=defaultTuning;this.defaultVinyl=defaultVinyl;
        }
    }
    private static final Model[] MODELS={
        new Model("vaz2111","ВАЗ-2111","car_vaz_2111",250_000,"ОБЫЧНЫЙ",2000,2012,170_000,290_000,false,false),
        new Model("lancerx","Mitsubishi Lancer X","car_lancer_x",750_000,"ОБЫЧНЫЙ",2008,2015,150_000,280_000,false,false),
        new Model("uazpatriot","УАЗ Патриот","car_uaz_patriot",1_200_000,"РЕДКИЙ",2014,2023,55_000,190_000,false,false),
        new Model("gclass","Mercedes-Benz G-Class","car_g_class",14_000_000,"ЭПИЧЕСКИЙ",2008,2018,45_000,175_000,false,false),
        new Model("gtr","Nissan GT-R","car_nissan_gtr",6_000_000,"ЭПИЧЕСКИЙ",2010,2017,20_000,110_000,false,true),
        new Model("volga21","ГАЗ-21 Волга","car_volga_21",1_500_000,"РЕДКИЙ",1960,1969,5_000,85_000,false,false),
        new Model("vaz2114","ВАЗ-2114","car_vaz_2114",130_000,"ОБЫЧНЫЙ",2005,2013,150_000,300_000,false,false),
        new Model("mark2","Toyota Mark II","car_mark_ii",1_200_000,"РЕДКИЙ",1996,2004,120_000,280_000,false,true),
        new Model("audiq3","Audi Q3","car_audi_q3",1_450_000,"РЕДКИЙ",2012,2017,75_000,190_000,false,false),
        new Model("kiaxline","Kia Rio X-Line","car_kia_xline",1_350_000,"РЕДКИЙ",2018,2021,45_000,185_000,false,false),
        new Model("octavia","Skoda Octavia","car_octavia",1_200_000,"РЕДКИЙ",2014,2019,80_000,230_000,false,false),
        new Model("vaz2112","ВАЗ-2112","car_vaz_2112",120_000,"ОБЫЧНЫЙ",2001,2008,180_000,310_000,false,false),
        new Model("moskvich3","Москвич 3","car_moskvich_3",1_800_000,"РЕДКИЙ",2023,2025,8_000,65_000,false,false),
        new Model("subaru","Subaru Impreza","car_subaru_impreza",900_000,"ОБЫЧНЫЙ",2008,2018,65_000,210_000,false,true),
        new Model("bmwm3","BMW M3","car_bmw_m3",3_900_000,"ЭПИЧЕСКИЙ",2014,2018,35_000,155_000,false,false),
        new Model("ferrari","Ferrari 458 Italia","car_ferrari",13_000_000,"ЭПИЧЕСКИЙ",2010,2015,8_000,70_000,false,false),
        new Model("huracan","Lamborghini Huracán","car_lamborghini_huracan",19_000_000,"ЛЕГЕНДАРНЫЙ",2015,2022,4_000,55_000,false,false),
        new Model("urus","Lamborghini Urus","car_lamborghini_urus",34_400_000,"ЛЕГЕНДАРНЫЙ",2019,2024,5_000,75_000,false,false),
        new Model("kugoo","Kugoo Max Speed","scooter_kugoo_max_speed",75_000,"ОБЫЧНЫЙ",2022,2026,600,6_500,true,false),
        new Model("navee","NAVEE ST3","scooter_navee_st3",125_000,"ОБЫЧНЫЙ",2024,2026,100,3_500,true,false),
        new Model("granta","LADA Granta", "car_lada_sedan",780_000,"ОБЫЧНЫЙ","АВТОМОБИЛЬ",2018,2025,35_000,170_000,false,false),
        new Model("vesta","LADA Vesta", "car_lada_sedan",1_350_000,"РЕДКИЙ","АВТОМОБИЛЬ",2019,2025,20_000,130_000,false,false),
        new Model("niva_legend","LADA Niva Legend", "car_niva_offroad",1_050_000,"РЕДКИЙ","АВТОМОБИЛЬ",2017,2025,25_000,140_000,false,false),
        new Model("niva_travel","LADA Niva Travel", "car_niva_offroad",1_300_000,"РЕДКИЙ","АВТОМОБИЛЬ",2021,2025,15_000,100_000,false,false),
        new Model("largus","LADA Largus", "car_vaz_2111",1_100_000,"РЕДКИЙ","АВТОМОБИЛЬ",2017,2024,35_000,160_000,false,false),
        new Model("gazelle_next","ГАЗель NEXT", "car_gaz_van",2_200_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2025,40_000,230_000,false,false),
        new Model("sobol_nn","ГАЗ Соболь NN", "car_gaz_van",2_500_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2023,2025,8_000,80_000,false,false),
        new Model("uaz_hunter","УАЗ Хантер", "car_uaz_patriot",950_000,"РЕДКИЙ","АВТОМОБИЛЬ",2010,2025,35_000,180_000,false,false),
        new Model("uaz_pickup","УАЗ Пикап", "car_uaz_patriot",1_450_000,"РЕДКИЙ","АВТОМОБИЛЬ",2018,2025,25_000,130_000,false,false),
        new Model("qashqai","Nissan Qashqai", "car_kia_xline",2_000_000,"РЕДКИЙ","АВТОМОБИЛЬ",2017,2024,30_000,150_000,false,true),
        new Model("patrol","Nissan Patrol", "car_g_class",8_500_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2014,2022,35_000,150_000,false,true),
        new Model("almera","Nissan Almera", "car_lada_sedan",750_000,"ОБЫЧНЫЙ","АВТОМОБИЛЬ",2014,2019,60_000,210_000,false,false),
        new Model("skyline_r34","Nissan Skyline R34", "car_nissan_new",5_800_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",1999,2002,25_000,120_000,false,true),
        new Model("camry","Toyota Camry", "car_toyota_new",2_700_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2017,2024,30_000,145_000,false,true),
        new Model("corolla","Toyota Corolla", "car_toyota_new",1_650_000,"РЕДКИЙ","АВТОМОБИЛЬ",2018,2024,25_000,135_000,false,true),
        new Model("rav4","Toyota RAV4", "car_niva_offroad",3_800_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2024,25_000,130_000,false,true),
        new Model("moskvich2141","Москвич-2141", "car_moskvich_retro",180_000,"ОБЫЧНЫЙ","АВТОМОБИЛЬ",1988,2001,80_000,250_000,false,false),
        new Model("moskvich6","Москвич 6", "car_lada_sedan",1_700_000,"РЕДКИЙ","АВТОМОБИЛЬ",2023,2025,5_000,55_000,false,false),
        new Model("fiat500","Fiat 500", "car_fiat_500",950_000,"РЕДКИЙ","АВТОМОБИЛЬ",2014,2022,35_000,150_000,false,true),
        new Model("fiatducato","Fiat Ducato", "car_gaz_van",2_100_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2017,2024,35_000,190_000,false,true),
        new Model("bike_mtb","Горный велосипед Carbon X", "prize_bicycle",180_000,"РЕДКИЙ","ВЕЛОСИПЕД",2022,2026,100,2_000,false,false),
        new Model("bike_road","Шоссейный велосипед Pro Race", "prize_bicycle",260_000,"ЭПИЧЕСКИЙ","ВЕЛОСИПЕД",2023,2026,50,1_200,false,false),
        new Model("scooter_premium","Электросамокат Premium GT", "prize_scooter",210_000,"ЭПИЧЕСКИЙ","ЭЛЕКТРОСАМОКАТ",2024,2026,50,2_200,true,false),
        new Model("scooter_city","Электросамокат City Pro", "prize_scooter",95_000,"ОБЫЧНЫЙ","ЭЛЕКТРОСАМОКАТ",2022,2026,100,4_000,true,false),
        new Model("speedboat","Катер Жухлый Wave 26", "prize_speedboat",5_800_000,"ЭПИЧЕСКИЙ","КАТЕР",2019,2025,80,1_600,false,false),
        new Model("yacht","Моторная яхта Жухлый Marina 48", "prize_yacht",48_000_000,"ЛЕГЕНДАРНЫЙ","ЯХТА",2017,2025,100,2_100,false,false),
        new Model("megayacht","Жухлый Ocean 90 · суперъяхта", "prize_yacht",250_000_000,"ЛЕГЕНДАРНЫЙ","ЯХТА",2022,2026,20,600,false,false),
        new Model("pc_rtx","Игровой ПК RTX · RGB Custom", "prize_pc",780_000,"РЕДКИЙ","КОМПЬЮТЕР",2024,2026,0,0,false,false),
        new Model("pc_ultra","Игровой ПК Ultra · RTX 5090", "prize_pc",1_650_000,"ЭПИЧЕСКИЙ","КОМПЬЮТЕР",2025,2026,0,0,false,false),
        new Model("pc_pro","Игровая станция Pro · жидкостное охлаждение", "prize_pc",1_250_000,"ЭПИЧЕСКИЙ","КОМПЬЮТЕР",2024,2026,0,0,false,false),
        new Model("ps5","PlayStation 5 Slim", "prize_console",58_000,"ОБЫЧНЫЙ","КОНСОЛЬ",2023,2026,0,0,false,false),
        new Model("ps5pro","PlayStation 5 Pro", "prize_console",92_000,"ОБЫЧНЫЙ","КОНСОЛЬ",2024,2026,0,0,false,false),
        new Model("iphone15pro","iPhone 15 Pro", "prize_phone",72_000,"ОБЫЧНЫЙ","СМАРТФОН",2023,2024,0,0,false,false),
        new Model("iphone15promax","iPhone 15 Pro Max", "prize_phone",88_000,"ОБЫЧНЫЙ","СМАРТФОН",2023,2024,0,0,false,false),
        new Model("iphone16pro","iPhone 16 Pro", "prize_phone",96_000,"ОБЫЧНЫЙ","СМАРТФОН",2024,2025,0,0,false,false),
        new Model("iphone16promax","iPhone 16 Pro Max", "prize_phone",115_000,"ОБЫЧНЫЙ","СМАРТФОН",2024,2025,0,0,false,false),
        new Model("iphone17pro","iPhone 17 Pro", "prize_phone",145_000,"РЕДКИЙ","СМАРТФОН",2025,2026,0,0,false,false),
        new Model("iphone17promax","iPhone 17 Pro Max", "prize_phone",168_000,"РЕДКИЙ","СМАРТФОН",2025,2026,0,0,false,false),
        new Model("iphone18pro","iPhone 18 Pro", "prize_phone",190_000,"ЭПИЧЕСКИЙ","СМАРТФОН",2026,2026,0,0,false,false),
        new Model("iphone18promax","iPhone 18 Pro Max", "prize_phone",220_000,"ЭПИЧЕСКИЙ","СМАРТФОН",2026,2026,0,0,false,false),
        new Model("porsche911","Porsche 911 Carrera 4S","car_porsche_911",19_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2025,5_000,75_000,false,true),
        new Model("porschecayenne","Porsche Cayenne Turbo","car_porsche_cayenne",10_500_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2025,15_000,105_000,false,true),
        new Model("hummerh2","Hummer H2","car_hummer_h2",6_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2005,2009,75_000,220_000,false,false),
        new Model("mclaren720s","McLaren 720S","car_mclaren_720s",35_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2018,2023,2_000,35_000,false,false),
        new Model("hellcat","Dodge Challenger SRT Hellcat","car_dodge_hellcat",10_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2015,2023,10_000,85_000,false,false),
        new Model("daytonasp3","Ferrari Daytona SP3","car_ferrari_daytona",260_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2022,2026,100,2_000,false,false),
        new Model("fordraptor","Ford F-150 Raptor","car_ford_raptor",13_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2025,10_000,100_000,false,false),
        new Model("fordfocus","Ford Focus","car_ford_focus",1_600_000,"РЕДКИЙ","АВТОМОБИЛЬ",2018,2025,20_000,160_000,false,false),
        new Model("toyotatundra","Toyota Tundra","car_toyota_tundra",11_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2019,2025,10_000,95_000,false,true),
        new Model("bmwx5","BMW X5","car_bmw_x5",9_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2024,20_000,130_000,false,false),
        new Model("grantasport","LADA Granta Sport · обвес","car_granta_sport",1_500_000,"РЕДКИЙ","АВТОМОБИЛЬ",2020,2025,5_000,90_000,false,false,"Обвес Stage 1","Без винила"),
        new Model("vaz2109tuned","ВАЗ-2109 · обвес","car_vaz_2109_tuned",270_000,"РЕДКИЙ","АВТОМОБИЛЬ",1987,2004,90_000,260_000,false,false,"Обвес Stage 1","Без винила"),
        new Model("cybertruck","Tesla Cybertruck","car_tesla_cybertruck",18_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2024,2026,500,18_000,false,false),
        new Model("supratuned","Toyota Supra · widebody","car_toyota_supra_tuned",9_500_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2020,2025,5_000,65_000,false,true,"Обвес Stage 2","Рубиновая линия"),
        new Model("vestasport","LADA Vesta Sport · обвес","car_vesta_sport",2_400_000,"РЕДКИЙ","АВТОМОБИЛЬ",2020,2025,5_000,90_000,false,false,"Обвес Stage 1","Без винила"),
        new Model("m3g80","BMW M3 G80 · градиентный обвес","car_bmw_m3_g80",14_500_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2021,2025,3_000,55_000,false,false,"Обвес Stage 2","Градиент синий → фуксия"),
        new Model("eclipse_neon","Mitsubishi Eclipse · Neon Kit","car_mitsubishi_eclipse",1_900_000,"РЕДКИЙ","АВТОМОБИЛЬ",1995,2005,70_000,210_000,false,true,"Обвес Stage 2","Неоновый циан"),
        new Model("mazdarx7","Mazda RX-7 FD · обвес","car_mazda_rx7",7_500_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",1992,2002,35_000,145_000,false,true,"Обвес Stage 2","Рубиновая линия"),
        new Model("e46gtr","BMW M3 E46 GTR · подсветка","car_bmw_e46_gtr",18_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2001,2006,8_000,65_000,false,false,"Обвес Stage 2","Фиолетовый неон"),
        new Model("civic_coupe","Honda Civic Coupe · Neon Kit","car_honda_civic_coupe",2_300_000,"РЕДКИЙ","АВТОМОБИЛЬ",1998,2020,35_000,180_000,false,true,"Обвес Stage 1","Неоновый циан"),
        new Model("huracan_vinyl","Lamborghini Huracán · Vice Vinyl","car_huracan_vinyl",22_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2018,2025,2_000,35_000,false,false,"Обвес Stage 2","Vice City · рубин и циан"),
        new Model("niva_sport","LADA Niva Sport · Black Kit","car_niva_sport",3_200_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2024,2026,500,25_000,false,false,"Обвес Stage 1","Чёрный спорт · красный акцент"),
        new Model("temerario","Lamborghini Temerario · матовый оранжевый","car_lamborghini_temerario",50_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",2025,2026,100,8_000,false,false),
        new Model("evo9","Mitsubishi Lancer Evolution IX · красный обвес","car_lancer_evo9",2_800_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2005,2007,55_000,160_000,false,true,"Обвес Stage 2","Красный ралли"),
        new Model("ferrari_f40","Ferrari F40 · красный","car_ferrari_f40",180_000_000,"ЛЕГЕНДАРНЫЙ","АВТОМОБИЛЬ",1987,1992,2_000,35_000,false,false),
        new Model("w124","Mercedes-Benz W124 · чёрный обвес","car_mercedes_w124",1_600_000,"РЕДКИЙ","АВТОМОБИЛЬ",1989,1996,80_000,240_000,false,false,"Обвес Stage 1","Чёрный классик"),
        new Model("audi_rs7","Audi RS 7 Sportback · обвес","car_audi_rs7",11_000_000,"ЭПИЧЕСКИЙ","АВТОМОБИЛЬ",2018,2025,8_000,90_000,false,false,"Обвес Stage 1","Без винила"),
        new Model("kugoo_kirin_g4","Kugoo Kirin G4","scooter_kugoo_kirin_g4",140_000,"РЕДКИЙ","ЭЛЕКТРОСАМОКАТ",2024,2026,100,3_000,true,false),
        new Model("zhcoins10","10 Жухлых Койнов","coin_zhukhly",1_000_000,"РЕДКИЙ","ЖУХЛЫЙ КОЙН",2026,2026,0,0,false,false)
    };
    private static final class Item {
        String id,modelId,name,asset,tier,category,city,route,boughtFrom,tuning,vinyl;
        long price,year,mileage;
        int coinAmount;
        boolean scooter;
        JSONObject json(){JSONObject j=new JSONObject();try{j.put("id",id);j.put("modelId",modelId);j.put("name",name);j.put("asset",asset);j.put("tier",tier);j.put("category",category);j.put("city",city);j.put("route",route);j.put("boughtFrom",boughtFrom);j.put("price",price);j.put("year",year);j.put("mileage",mileage);j.put("scooter",scooter);j.put("coinAmount",coinAmount);j.put("tuning",tuning);j.put("vinyl",vinyl);}catch(Exception ignored){}return j;}
        static Item from(JSONObject j){Item x=new Item();x.id=j.optString("id",UUID.randomUUID().toString());x.modelId=j.optString("modelId");x.name=j.optString("name");x.asset=j.optString("asset");x.tier=j.optString("tier");x.scooter=j.optBoolean("scooter");x.category=j.optString("category",x.scooter?"ЭЛЕКТРОСАМОКАТ":"АВТОМОБИЛЬ");x.city=j.optString("city");x.route=j.optString("route");x.boughtFrom=j.optString("boughtFrom");x.price=j.optLong("price");x.year=j.optLong("year");x.mileage=j.optLong("mileage");x.coinAmount=j.optInt("coinAmount",0);x.tuning=j.optString("tuning","Заводской");x.vinyl=j.optString("vinyl","Без винила");if(x.category.isEmpty())x.category=x.scooter?"ЭЛЕКТРОСАМОКАТ":"АВТОМОБИЛЬ";return x;}
    }
    private static String rub(long n){return NumberFormat.getIntegerInstance(new Locale("ru","RU")).format(n)+" ₽";}
    private static int dp(Context c,float n){return (int)(n*c.getResources().getDisplayMetrics().density+.5f);}
    private static GradientDrawable bg(Context c,int[] colors,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);d.setCornerRadius(dp(c,22));if(stroke!=0)d.setStroke(dp(c,2),stroke);return d;}
    private static TextView text(Context c,String value,int size,int color,boolean bold){TextView t=new TextView(c);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private static void pad(Context c,View v,int l,int t,int r,int b){v.setPadding(dp(c,l),dp(c,t),dp(c,r),dp(c,b));}
    private static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private static TextView action(Context c,String label,int[] colors,int stroke,Runnable run){TextView b=text(c,label,14,WHITE,true);b.setGravity(Gravity.CENTER);pad(c,b,12,14,12,14);b.setBackground(bg(c,colors,stroke));b.setOnClickListener(v->run.run());return b;}
    private static LinearLayout panel(Context c,int[] colors,int stroke){LinearLayout p=col(c);pad(c,p,16,14,16,14);p.setBackground(bg(c,colors,stroke));return p;}
    private static ImageView image(Context c,String asset,int width,int height){ImageView v=new ImageView(c);int id=c.getResources().getIdentifier(asset,"drawable",c.getPackageName());if(id!=0)v.setImageResource(id);v.setScaleType(ImageView.ScaleType.CENTER_CROP);v.setBackground(bg(c,new int[]{0xff111827,0xff26172e},0xffd9a83b));v.setClipToOutline(true);v.setElevation(dp(c,4));return v;}
    private static FrameLayout prizeArt(Context c,Item item,int width,int height){
        FrameLayout art=new FrameLayout(c);art.setBackground(bg(c,new int[]{0xff101827,0xff21172e},0xffd9a83b));art.setClipToOutline(true);
        ImageView picture=image(c,item.asset,width,height);picture.setBackgroundColor(Color.TRANSPARENT);picture.setScaleType(ImageView.ScaleType.FIT_CENTER);pad(c,picture,5,4,5,4);art.addView(picture,new FrameLayout.LayoutParams(-1,-1));
        if("АВТОМОБИЛЬ".equals(item.category)){
            if(!"Заводской".equals(item.tuning)){TuningOverlayView tuning=new TuningOverlayView(c,item.tuning,item.vinyl);art.addView(tuning,new FrameLayout.LayoutParams(-1,-1));}
            TextView plate=text(c,"ЖУХЛЫЙ БАНК",width>200?7:5,0xffffe39a,true);plate.setGravity(Gravity.CENTER);plate.setLetterSpacing(.035f);plate.setBackground(bg(c,new int[]{0xff111820,0xff17131b},0xffffcb60));FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(dp(c,width>200?72:52),dp(c,width>200?13:11),Gravity.BOTTOM|Gravity.LEFT);pp.leftMargin=dp(c,width>200?width*.28f:width*.19f);pp.bottomMargin=dp(c,height>100?height*.27f:height*.24f);art.addView(plate,pp);
        }
        return art;
    }
    private static void addLine(LinearLayout p,View v,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);if(top>0)lp.topMargin=dp(p.getContext(),top);p.addView(v,lp);}
    private static String balanceText(Wallet w){return "Баланс: "+rub((long)w.balance());}

    public static int inventoryCount(Context c){return readInventory(c).length();}
    public static void open(Activity a,Wallet wallet){
        Dialog d=new Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen);FrameLayout frame=new FrameLayout(a);frame.setBackgroundColor(BG);
        d.setContentView(frame);Window w=d.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);w.setLayout(-1,-1);w.setStatusBarColor(BG);w.setNavigationBarColor(BG);}
        renderLobby(a,wallet,d,frame,a.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getLong("last_bet",MIN_BET));d.show();if(w!=null)w.setLayout(-1,-1);
    }
    private static Item makeItem(Context c,Model m){
        Item x=new Item();x.id=UUID.randomUUID().toString();x.modelId=m.id;x.name=m.name;x.asset=m.asset;x.tier=m.tier;x.category=m.category;x.price=m.price;x.scooter=m.scooter;x.coinAmount=m.id.equals("zhcoins10")?10:0;x.tuning="Заводской";x.vinyl="Без винила";
        if(m.category.equals("АВТОМОБИЛЬ")){if(!m.defaultTuning.isEmpty()){x.tuning=m.defaultTuning;x.vinyl=m.defaultVinyl;}else{double style=RNG.nextDouble();if(style<.08){x.tuning="Обвес Stage 2";String[] vinyls={"Неон-жёлтый", "Рубиновая линия", "Кибер-циан", "Жухлый VIP"};x.vinyl=vinyls[RNG.nextInt(vinyls.length)];}else if(style<.30){x.tuning="Обвес Stage 1";}}}
        x.year=m.yearMin+RNG.nextInt(Math.max(1,m.yearMax-m.yearMin+1));x.mileage=m.kmMin+RNG.nextInt(Math.max(1,m.kmMax-m.kmMin+1));
        String[] cities=m.farEast?new String[]{"Владивосток","Хабаровск","Находка"}:new String[]{"Москва","Казань","Екатеринбург","Санкт-Петербург","Новосибирск","Уфа"};
        x.city=cities[RNG.nextInt(cities.length)];
        boolean vehicle=m.category.equals("АВТОМОБИЛЬ")||m.category.equals("КАТЕР")||m.category.equals("ЯХТА");
        x.boughtFrom=m.id.equals("zhcoins10")?"резерв Жухлого Банка":vehicle?(RNG.nextBoolean()?"дилер с пробегом":"частный владелец"):m.category.equals("КОМПЬЮТЕР")?"сборочная студия":"магазин техники";
        String destination=cities[RNG.nextInt(cities.length)];if(destination.equals(x.city))destination="Уфа";
        String method=m.category.equals("ЯХТА")||m.category.equals("КАТЕР")?"морская перевозка и доставка":m.category.equals("АВТОМОБИЛЬ")?(m.farEast?"автовоз и железная дорога":"автовоз"):"защищённая доставка";
        x.route=m.id.equals("zhcoins10")?"виртуальное начисление в профиль Жухлого Банка":x.city+" → "+destination+" · "+method;
        return x;
    }
    private static double successChance(long bet){
        if(bet<2_000_000L)return .06;
        if(bet<5_000_000L)return .09;
        if(bet<10_000_000L)return .12;
        if(bet<20_000_000L)return .17;
        if(bet<50_000_000L)return .23;
        if(bet<100_000_000L)return .31;
        return .38;
    }
    private static String successChanceLabel(long bet){return String.format(Locale.US,"%.0f%%",successChance(bet)*100);}
    private static double ferrariChance(long bet){if(bet>13_000_000L)return 0;double progress=(double)(bet-MIN_BET)/Math.max(1L,(13_000_000L-MIN_BET));return .00008+Math.max(0,Math.min(1,progress))*.00052;}
    private static String ferrariChanceLabel(long bet){double chance=ferrariChance(bet);return chance<=0?"недоступен":("1 из "+NumberFormat.getIntegerInstance(Locale.US).format(Math.round(1.0/chance)));}
    private static double prizeWeight(Model m,long bet){
        double tier=m.tier.equals("ОБЫЧНЫЙ")?1.0:m.tier.equals("РЕДКИЙ")?.18:m.tier.equals("ЭПИЧЕСКИЙ")?.025:.002;
        if(m.price>=100_000_000L)tier*=.0005;
        else if(m.tier.equals("ЭПИЧЕСКИЙ"))tier*=1.0+Math.min(4.0,bet/20_000_000.0)*.20;
        else if(m.tier.equals("ЛЕГЕНДАРНЫЙ"))tier*=1.0+Math.min(4.0,bet/20_000_000.0)*.55;
        return tier;
    }
    private static Model weightedPick(ArrayList<Model> pool,long bet){
        double total=0;for(Model m:pool)total+=prizeWeight(m,bet);
        if(total<=0)return pool.get(RNG.nextInt(pool.size()));double roll=RNG.nextDouble()*total;
        for(Model m:pool){roll-=prizeWeight(m,bet);if(roll<=0)return m;}return pool.get(pool.size()-1);
    }
    private static Item draw(Context c,long bet){
        // Вероятность приза дороже ставки растёт только по заранее видимым ступеням.
        ArrayList<Model> profitable=new ArrayList<>(),loss=new ArrayList<>();Model ferrari=null;
        for(Model m:MODELS){if(m.id.equals("ferrari")){ferrari=m;continue;}if(m.price>=bet)profitable.add(m);else loss.add(m);}
        if(profitable.isEmpty())for(Model m:MODELS)if(m.id.equals("megayacht"))profitable.add(m);
        if(loss.isEmpty())for(Model m:MODELS)if(m.price<bet)loss.add(m);
        double ferrariOdds=ferrari==null?0:ferrariChance(bet);
        double roll=RNG.nextDouble();
        if(roll<ferrariOdds&&ferrari!=null)return makeItem(c,ferrari);
        Model picked=roll<successChance(bet)?weightedPick(profitable,bet):weightedPick(loss,bet);
        return makeItem(c,picked);
    }
    private static String itemCondition(Item item){
        if(item.category.equals("ЖУХЛЫЙ КОЙН"))return "Награда: "+item.coinAmount+" Жухлых Койнов · начислено в профиль";
        if(item.category.equals("АВТОМОБИЛЬ")){String state=item.year+" год · пробег "+String.format(Locale.US,"%,d",item.mileage)+" км";if(!"Заводской".equals(item.tuning))state+=" · "+item.tuning;if(!"Без винила".equals(item.vinyl))state+=" · винил "+item.vinyl;return state+" · рамка Жухлый Банк";}
        if(item.category.equals("КАТЕР")||item.category.equals("ЯХТА"))return item.year+" год · наработка "+String.format(Locale.US,"%,d",item.mileage)+" моточасов";
        if(item.category.equals("ВЕЛОСИПЕД")||item.category.equals("ЭЛЕКТРОСАМОКАТ"))return item.year+" год · пробег "+String.format(Locale.US,"%,d",item.mileage)+" км";
        return item.year+" год · состояние проверено";
    }
    private static void renderLobby(Activity a,Wallet wallet,Dialog dialog,FrameLayout frame,long requestedBet){
        frame.removeAllViews();
        ImageView bgImage=stageImage(a); frame.addView(bgImage,new FrameLayout.LayoutParams(-1,-1));
        frame.addView(new BrandingView(a),new FrameLayout.LayoutParams(-1,-1));
        frame.addView(new SnowView(a),new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(a);shade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x3c070b12,0x25070b12,0x50070b12}));frame.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        TextView back=text(a,"‹  НАЗАД",15,CYAN,true);pad(a,back,16,10,16,10);back.setBackground(bg(a,new int[]{0x99111c2a,0x99111c2a},0x8877e8f3));FrameLayout.LayoutParams blp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);blp.setMargins(dp(a,14),dp(a,14),0,0);frame.addView(back,blp);back.setOnClickListener(v->dialog.dismiss());
        TextView title=text(a,"ЖУХЛЫЕ КОНТЕЙНЕРЫ",22,GOLD,true);title.setGravity(Gravity.CENTER);title.setShadowLayer(dp(a,9),0,dp(a,2),0xff401629);FrameLayout.LayoutParams tlp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);tlp.topMargin=dp(a,58);frame.addView(title,tlp);
        TextView subtitle=text(a,"КРЫША · НОЧНОЙ АУКЦИОН · КАМЕРА 01",10,WHITE,true);subtitle.setGravity(Gravity.CENTER);subtitle.setLetterSpacing(.10f);subtitle.setShadowLayer(dp(a,5),0,dp(a,1),0xff07111c);FrameLayout.LayoutParams slp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);slp.topMargin=dp(a,91);frame.addView(subtitle,slp);
        LinearLayout selection=new LinearLayout(a);selection.setOrientation(LinearLayout.HORIZONTAL);selection.setGravity(Gravity.CENTER);FrameLayout.LayoutParams selp=new FrameLayout.LayoutParams(-1,dp(a,112),Gravity.TOP);selp.topMargin=dp(a,330);selp.leftMargin=dp(a,9);selp.rightMargin=dp(a,9);frame.addView(selection,selp);
        frame.post(()->{int frameHeight=frame.getHeight();if(frameHeight>0){FrameLayout.LayoutParams hit=(FrameLayout.LayoutParams)selection.getLayoutParams();hit.topMargin=Math.round(frameHeight*.405f);hit.height=Math.round(frameHeight*.145f);selection.setLayoutParams(hit);}});
        final long[] bet={Math.max(MIN_BET,Math.min(MAX_BET,requestedBet))};final int[] selected={-1};final FrameLayout[] boxes=new FrameLayout[8];
        for(int i=0;i<8;i++){
            final int ix=i;
            FrameLayout hotspot=new FrameLayout(a);
            hotspot.setBackground(bg(a,new int[]{0x00000000,0x00000000},0));
            TextView tag=text(a,String.format(Locale.US,"%02d",i+1),11,WHITE,true);
            tag.setGravity(Gravity.CENTER);
            tag.setBackground(bg(a,new int[]{0xcc102239,0xcc24143a},0xff71eaff));
            FrameLayout.LayoutParams taglp=new FrameLayout.LayoutParams(dp(a,26),dp(a,26),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
            taglp.topMargin=dp(a,4);hotspot.addView(tag,taglp);
            selection.addView(hotspot,new LinearLayout.LayoutParams(0,-1,1));boxes[i]=hotspot;
            hotspot.setOnClickListener(v->{
                selected[0]=ix;
                for(int z=0;z<8;z++){
                    TextView chip=(TextView)boxes[z].getChildAt(0);
                    chip.setTextColor(z==ix?0xff071018:WHITE);
                    chip.setBackground(bg(a,z==ix?new int[]{0xffffe480,0xffffa83d}:new int[]{0xcc102239,0xcc24143a},z==ix?0xffffe480:0xff71eaff));
                    boxes[z].setBackground(bg(a,z==ix?new int[]{0x55ffe480,0x33ff9b37}:new int[]{0x00000000,0x00000000},z==ix?0xffffdc71:0));
                }
            });
        }
        LinearLayout bottom=col(a);pad(a,bottom,17,14,17,18);bottom.setBackground(bg(a,new int[]{0xee07111b,0xf20b101d,0xf122122c},0xff7c4c9f));FrameLayout.LayoutParams btp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);frame.addView(bottom,btp);
        LinearLayout hud=panel(a,new int[]{0xe2183c54,0xe2231b37},0xff5ed5e4);TextView balance=text(a,balanceText(wallet),15,WHITE,true);addLine(hud,balance,0);TextView market=text(a,"Оценка приза зависит от модели, года и состояния · демо-рынок",10,MUTED,false);addLine(hud,market,4);addLine(bottom,hud,0);
        LinearLayout betPanel=panel(a,new int[]{0xec271333,0xec131b2b},0xffba57d8);TextView betLabel=text(a,"СТАВКА НА ОТКРЫТИЕ",11,0xfff0b2ff,true);betLabel.setGravity(Gravity.CENTER);addLine(betPanel,betLabel,0);
        TextView betValue=text(a,rub(bet[0]),26,WHITE,true);betValue.setGravity(Gravity.CENTER);addLine(betPanel,betValue,2);
        LinearLayout controls=row(a);TextView minus=action(a,"− 100 000",new int[]{0xff65314f,0xff3f2343},0xffad5dba,()->{});TextView plus=action(a,"+ 100 000",new int[]{0xff65314f,0xff3f2343},0xffad5dba,()->{});controls.addView(minus,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(0,-2,1);pl.leftMargin=dp(a,8);controls.addView(plus,pl);addLine(betPanel,controls,6);
        TextView hint=text(a,"МИНИМУМ 900 000 ₽  ·  СЛЕДУЮЩЕЕ ОТКРЫТИЕ +100 000 ₽",10,MUTED,true);hint.setGravity(Gravity.CENTER);addLine(betPanel,hint,6);
        TextView odds=text(a,"ШАНС ПРИЗА ДОРОЖЕ СТАВКИ: "+successChanceLabel(bet[0])+"  ·  Ferrari 458: "+ferrariChanceLabel(bet[0]),10,CYAN,true);odds.setGravity(Gravity.CENTER);addLine(betPanel,odds,5);
        TextView tuneInfo=text(a,"АВТО: 70% СТОК · 22% ОБВЕС · 8% ОБВЕС + ВИНИЛ",9,MUTED,true);tuneInfo.setGravity(Gravity.CENTER);addLine(betPanel,tuneInfo,4);addLine(bottom,betPanel,9);
        Runnable refreshOdds=()->odds.setText("ШАНС ПРИЗА ДОРОЖЕ СТАВКИ: "+successChanceLabel(bet[0])+"  ·  Ferrari 458: "+ferrariChanceLabel(bet[0]));
        minus.setOnClickListener(v->{bet[0]=Math.max(MIN_BET,bet[0]-BET_STEP);betValue.setText(rub(bet[0]));refreshOdds.run();});plus.setOnClickListener(v->{bet[0]=Math.min(MAX_BET,bet[0]+BET_STEP);betValue.setText(rub(bet[0]));refreshOdds.run();});
        refreshOdds.run();
        TextView open=action(a,"✦  ВЫБРАТЬ И ОТКРЫТЬ КОНТЕЙНЕР  ✦",new int[]{0xffef3155,0xffb50e40,0xff5b1746},GOLD,()->{});addLine(bottom,open,9);
        TextView foot=text(a,"ЧЕСТНЫЕ ДЕМО-ШАНСЫ · ВИРТУАЛЬНЫЕ ЦЕНЫ И ВЫИГРЫШИ",9,MUTED,true);foot.setGravity(Gravity.CENTER);addLine(bottom,foot,8);
        open.setOnClickListener(v->{if(selected[0]<0){Toast.makeText(a,"Нажми на один из восьми контейнеров",Toast.LENGTH_SHORT).show();return;}if(wallet.balance()<bet[0]||!wallet.charge(bet[0])){Toast.makeText(a,"На балансе не хватает на эту ставку",Toast.LENGTH_SHORT).show();return;}a.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putLong("last_bet",bet[0]).apply();long next=Math.min(MAX_BET,bet[0]+BET_STEP);a.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putLong("last_bet",next).apply();showReveal(a,wallet,dialog,frame,draw(a,bet[0]),bet[0],selected[0]);});
    }
    private static ImageView stageImage(Context a){ImageView v=new ImageView(a);int hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);v.setImageResource(hour>=7&&hour<19?R.drawable.containers_rooftop_day_bg:R.drawable.containers_rooftop_bg);v.setScaleType(ImageView.ScaleType.CENTER_CROP);return v;}
    private static final class BrandingView extends View{private final android.graphics.Paint p=new android.graphics.Paint(3);BrandingView(Context c){super(c);setLayerType(View.LAYER_TYPE_HARDWARE,null);}protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),y=h*.347f,x=w*.035f,pw=w*.93f,ph=dp(getContext(),48);android.graphics.Path spray=new android.graphics.Path();spray.moveTo(x,y-ph*.52f);spray.lineTo(x+pw*.08f,y-ph*.44f);spray.lineTo(x+pw*.24f,y-ph*.55f);spray.lineTo(x+pw*.48f,y-ph*.42f);spray.lineTo(x+pw*.72f,y-ph*.52f);spray.lineTo(x+pw,y-ph*.40f);spray.lineTo(x+pw,y+ph*.43f);spray.lineTo(x+pw*.77f,y+ph*.54f);spray.lineTo(x+pw*.49f,y+ph*.42f);spray.lineTo(x+pw*.23f,y+ph*.52f);spray.lineTo(x,y+ph*.40f);spray.close();p.setColor(0x9e130c1b);p.setStyle(android.graphics.Paint.Style.FILL);c.drawPath(spray,p);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),2));p.setColor(0xffffb947);c.drawPath(spray,p);android.graphics.Path streak=new android.graphics.Path();streak.moveTo(x+dp(getContext(),3),y+ph*.36f);streak.cubicTo(w*.25f,y+ph*.58f,w*.72f,y+ph*.20f,x+pw-dp(getContext(),3),y+ph*.38f);p.setStrokeWidth(dp(getContext(),3));p.setColor(0xffe83477);c.drawPath(streak,p);android.graphics.Path cyan=new android.graphics.Path();cyan.moveTo(x+dp(getContext(),3),y-ph*.36f);cyan.cubicTo(w*.35f,y-ph*.62f,w*.65f,y-ph*.10f,x+pw-dp(getContext(),3),y-ph*.31f);p.setStrokeWidth(dp(getContext(),2));p.setColor(0xff65e7f2);c.drawPath(cyan,p);p.setStyle(android.graphics.Paint.Style.FILL);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextSize(dp(getContext(),20));p.setShadowLayer(dp(getContext(),6),0,0,0xfffc8b42);p.setColor(Color.WHITE);c.drawText("ЖУХЛЫЙ БАНК",w*.53f,y+dp(getContext(),7),p);p.clearShadowLayer();p.setTextSize(dp(getContext(),34));p.setColor(0xffffd66f);c.drawText("Ж",w*.17f,y+dp(getContext(),11),p);p.setTextSize(dp(getContext(),5));p.setColor(0xffffdc72);Random r=new Random(8);for(int i=0;i<36;i++){float sx=x+r.nextFloat()*pw,sy=y-ph*.65f+r.nextFloat()*ph*1.3f;c.drawCircle(sx,sy,dp(getContext(),i%4==0?1:0.6f),p);}p.clearShadowLayer();p.setStyle(android.graphics.Paint.Style.FILL);}}
    private static final class SnowView extends View{
        private final Random r=new Random(41);private final float[] x=new float[180],y=new float[180],speed=new float[180],radius=new float[180];private final android.graphics.Paint p=new android.graphics.Paint(3);
        SnowView(Context c){super(c);setLayerType(View.LAYER_TYPE_HARDWARE,null);for(int i=0;i<x.length;i++){x[i]=r.nextFloat();y[i]=r.nextFloat();speed[i]=.0024f+r.nextFloat()*.0075f;radius[i]=i%7==0?2.2f+r.nextFloat()*1.8f:.65f+r.nextFloat()*1.45f;}p.setColor(Color.WHITE);}
        protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();for(int i=0;i<x.length;i++){float wind=(float)Math.sin((y[i]*4.5f)+i*.23f)*.0008f+.0002f;y[i]+=speed[i];x[i]+=wind;if(y[i]>1.04f){y[i]=-.04f;x[i]=r.nextFloat();}float px=x[i]*w,py=y[i]*h;int alpha=(int)Math.min(245,105+radius[i]*45);p.setAlpha(alpha);float flake=dp(getContext(),radius[i]);if(radius[i]>2.6f){p.setStrokeWidth(Math.max(dp(getContext(),1),flake*.65f));c.drawLine(px,py,px-wind*w*3,py+flake*2.7f,p);}else c.drawCircle(px,py,flake,p);}p.setAlpha(255);postInvalidateDelayed(36);}
    }
    private static void showReveal(Activity a,Wallet wallet,Dialog dialog,FrameLayout frame,Item prize,long bet,int selectedBox){
        playOpeningSound(a);
        if(prize.coinAmount>0){long current=a.getPreferences(0).getLong("coinWallet",a.getSharedPreferences("zhukhly_coin_wallet",Context.MODE_PRIVATE).getLong("balance",1L));a.getPreferences(0).edit().putLong("coinWallet",current+prize.coinAmount).commit();}
        frame.removeAllViews();
        ImageView stage=stageImage(a);frame.addView(stage,new FrameLayout.LayoutParams(-1,-1));
        frame.addView(new BrandingView(a),new FrameLayout.LayoutParams(-1,-1));
        frame.addView(new SnowView(a),new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(a);shade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x33030a13,0x16030a13,0x52030a13}));frame.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout layout=col(a);FrameLayout.LayoutParams all=new FrameLayout.LayoutParams(-1,-1);all.setMargins(dp(a,12),dp(a,12),dp(a,12),dp(a,8));frame.addView(layout,all);
        LinearLayout top=col(a);TextView badge=text(a,"КАМЕРА 01  ·  КОНТЕЙНЕР №"+String.format(Locale.US,"%02d",selectedBox+1),12,CYAN,true);badge.setGravity(Gravity.CENTER);badge.setShadowLayer(dp(a,7),0,0,0xff38dafa);addLine(top,badge,0);TextView revealTitle=text(a,"КАМЕРА ПОДЪЕЗЖАЕТ",18,GOLD,true);revealTitle.setGravity(Gravity.CENTER);revealTitle.setShadowLayer(dp(a,8),0,0,0xffff8c2c);addLine(top,revealTitle,4);layout.addView(top,new LinearLayout.LayoutParams(-1,-2));
        FrameLayout scene=new FrameLayout(a);LinearLayout.LayoutParams sceneLp=new LinearLayout.LayoutParams(-1,0,1);sceneLp.topMargin=dp(a,8);sceneLp.bottomMargin=dp(a,8);layout.addView(scene,sceneLp);
        BeamView beams=new BeamView(a);beams.setAlpha(0f);scene.addView(beams,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout container=new FrameLayout(a);FrameLayout.LayoutParams containerLp=new FrameLayout.LayoutParams(dp(a,286),dp(a,158),Gravity.TOP|Gravity.CENTER_HORIZONTAL);containerLp.topMargin=dp(a,14);scene.addView(container,containerLp);
        ContainerFrameView frameArt=new ContainerFrameView(a);container.addView(frameArt,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout doors=row(a);doors.setGravity(Gravity.CENTER);FrameLayout.LayoutParams doorsLp=new FrameLayout.LayoutParams(-1,-1);doorsLp.setMargins(dp(a,12),dp(a,12),dp(a,12),dp(a,8));container.addView(doors,doorsLp);
        DoorLeafView left=new DoorLeafView(a,true),right=new DoorLeafView(a,false);doors.addView(left,new LinearLayout.LayoutParams(0,-1,1));LinearLayout.LayoutParams rightLp=new LinearLayout.LayoutParams(0,-1,1);rightLp.leftMargin=dp(a,3);doors.addView(right,rightLp);
        TextView lock=text(a,"Ж",20,GOLD,true);lock.setGravity(Gravity.CENTER);GradientDrawable lockBg=bg(a,new int[]{0xffa51b36,0xff5d1530},0xffffd66f);lock.setBackground(lockBg);FrameLayout.LayoutParams locklp=new FrameLayout.LayoutParams(dp(a,36),dp(a,36),Gravity.CENTER);container.addView(lock,locklp);
        LinearLayout carCard=col(a);carCard.setGravity(Gravity.CENTER);carCard.setBackground(bg(a,new int[]{0xb90a1721,0xcf111827,0xe90d101a},0xffffd16d));carCard.setElevation(dp(a,14));FrameLayout.LayoutParams carCardLp=new FrameLayout.LayoutParams(dp(a,286),dp(a,184),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);carCardLp.bottomMargin=dp(a,7);scene.addView(carCard,carCardLp);carCard.setAlpha(0f);carCard.setScaleX(.68f);carCard.setScaleY(.68f);carCard.setTranslationY(dp(a,85));
        FrameLayout car=prizeArt(a,prize,270,140);LinearLayout.LayoutParams carLp=new LinearLayout.LayoutParams(-1,0,1);pad(a,car,8,4,8,4);carCard.addView(car,carLp);TextView carTag=text(a,"ПРИЗ ПОЯВЛЯЕТСЯ НА ПЛОЩАДКЕ",9,CYAN,true);carTag.setGravity(Gravity.CENTER);addLine(carCard,carTag,0);
        HeadlightView headlights=new HeadlightView(a);headlights.setAlpha(0f);scene.addView(headlights,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout bottom=col(a);pad(a,bottom,14,10,14,12);bottom.setBackground(bg(a,new int[]{0xf1141b2b,0xf3221427},0xffffcd68));
        TextView name=text(a,prize.name,20,WHITE,true);name.setGravity(Gravity.CENTER);name.setAlpha(0f);addLine(bottom,name,0);
        TextView classLabel=text(a,prize.coinAmount>0?"ВАЛЮТА · ЖУХЛЫЕ КОЙНЫ":prize.category+" · "+prize.tier+"  ·  ОЦЕНКА "+rub(prize.price),13,GOLD,true);classLabel.setGravity(Gravity.CENTER);classLabel.setAlpha(0f);addLine(bottom,classLabel,2);
        long net=prize.price-bet;String outcome=prize.coinAmount>0?"БОНУС: +"+prize.coinAmount+" ЖКОЙН · ЭКВИВАЛЕНТ "+rub(prize.price):net>=0?"ДЕМО-ОЦЕНКА: +"+rub(net):"ДЕМО-ОЦЕНКА: −"+rub(-net);TextView profit=text(a,outcome,12,prize.coinAmount>0?0xff61e4bc:net>=0?0xff61e4bc:0xffff7082,true);profit.setGravity(Gravity.CENTER);profit.setAlpha(0f);addLine(bottom,profit,2);
        TextView details=text(a,itemCondition(prize),11,WHITE,false);details.setGravity(Gravity.CENTER);details.setAlpha(0f);addLine(bottom,details,3);
        TextView history=text(a,prize.coinAmount>0?"Койны автоматически зачислены на баланс профиля\nИх можно обменять на виртуальные рубли в разделе «Жухлый Койн»":"Куплен: "+prize.city+", "+prize.boughtFrom+"\nМаршрут: "+prize.route,10,MUTED,false);history.setGravity(Gravity.CENTER);history.setAlpha(0f);addLine(bottom,history,3);
        LinearLayout actions=row(a);TextView sell=action(a,prize.coinAmount>0?"ЗАЧИСЛЕНО  +"+prize.coinAmount+" ЖКОЙН":"ПРОДАТЬ БАНКУ  ·  "+rub(prize.price),new int[]{0xffffd974,0xffd58a32},0xffffedaa,()->{});TextView keep=action(a,"СОХРАНИТЬ В ИНВЕНТАРЕ",new int[]{0xff0d8493,0xff16495d},0xff71f3ff,()->{});if(prize.coinAmount>0){sell.setEnabled(false);keep.setVisibility(View.GONE);}actions.addView(sell,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams klp=new LinearLayout.LayoutParams(0,-2,1);klp.leftMargin=dp(a,7);actions.addView(keep,klp);actions.setAlpha(0f);addLine(bottom,actions,6);
        TextView next=action(a,"СЛЕДУЮЩЕЕ ОТКРЫТИЕ  ·  "+rub(Math.min(MAX_BET,bet+BET_STEP)),new int[]{0xff8a1b47,0xff411b44},0xffd184dc,()->{});next.setAlpha(0f);addLine(bottom,next,5);TextView close=text(a,"Закрыть",11,MUTED,false);close.setGravity(Gravity.CENTER);close.setAlpha(0f);addLine(bottom,close,2);layout.addView(bottom,new LinearLayout.LayoutParams(-1,-2));
        left.setTranslationX(0);right.setTranslationX(0);left.animate().translationX(-dp(a,152)).rotationY(-52).setStartDelay(620).setDuration(720).setInterpolator(new AccelerateDecelerateInterpolator()).start();right.animate().translationX(dp(a,152)).rotationY(52).setStartDelay(620).setDuration(720).setInterpolator(new AccelerateDecelerateInterpolator()).start();lock.animate().alpha(0f).setStartDelay(580).setDuration(180).start();
        new Handler(Looper.getMainLooper()).postDelayed(()->{revealTitle.setText("ФАРЫ ВКЛЮЧАЮТСЯ");beams.animate().alpha(.92f).setDuration(350).start();headlights.animate().alpha(1f).setDuration(520).start();},520);
        new Handler(Looper.getMainLooper()).postDelayed(()->{revealTitle.setText("ВЫПАЛ ПРИЗ");carCard.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0).setDuration(760).setInterpolator(new AccelerateDecelerateInterpolator()).start();name.animate().alpha(1f).setDuration(330).start();classLabel.animate().alpha(1f).setDuration(330).start();profit.animate().alpha(1f).setDuration(330).start();details.animate().alpha(1f).setDuration(330).start();history.animate().alpha(1f).setDuration(330).start();actions.animate().alpha(1f).setDuration(330).start();next.animate().alpha(1f).setDuration(330).start();close.animate().alpha(1f).setDuration(330).start();},1300);
        final boolean[] resolved={prize.coinAmount>0};sell.setOnClickListener(v->{if(resolved[0])return;resolved[0]=true;wallet.credit(prize.price);Toast.makeText(a,"Продано банку за "+rub(prize.price),Toast.LENGTH_LONG).show();sell.setText("ПРОДАНО");sell.setEnabled(false);keep.setEnabled(false);});keep.setOnClickListener(v->{if(resolved[0])return;resolved[0]=true;saveItem(a,prize);Toast.makeText(a,"Приз сохранён в профиле",Toast.LENGTH_LONG).show();keep.setText("В ИНВЕНТАРЕ");sell.setEnabled(false);keep.setEnabled(false);});next.setOnClickListener(v->{if(!resolved[0]){new AlertDialog.Builder(a).setTitle("Реши судьбу приза").setMessage("Сначала продай приз банку или сохрани его в инвентаре.").setPositiveButton("Понятно",null).show();return;}long saved=a.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getLong("last_bet",Math.min(MAX_BET,bet+BET_STEP));renderLobby(a,wallet,dialog,frame,Math.min(MAX_BET,Math.max(MIN_BET,saved)));});close.setOnClickListener(v->dialog.dismiss());
        String announcement=prize.coinAmount>0?"Выпал приз: "+prize.coinAmount+" Жухлых Койнов. Койны автоматически зачислены на баланс профиля.":"Выпал приз: "+prize.name+". "+itemCondition(prize)+". История: "+prize.boughtFrom+" в городе "+prize.city+". "+prize.route+". Банк предлагает продать за "+rub(prize.price)+".";
        new Handler(Looper.getMainLooper()).postDelayed(()->announcePrize(a,announcement),2500);
    }
    private static final class ContainerFrameView extends View{private final android.graphics.Paint p=new android.graphics.Paint(3);ContainerFrameView(Context c){super(c);}protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;p.setShader(new android.graphics.LinearGradient(0,0,w,h,new int[]{0xff9a2728,0xff541723,0xff231728},null,android.graphics.Shader.TileMode.CLAMP));c.drawRoundRect(0,0,w,h,dp(getContext(),8),dp(getContext(),8),p);p.setShader(null);p.setColor(0xffffd16d);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),3));c.drawRoundRect(dp(getContext(),3),dp(getContext(),3),w-dp(getContext(),3),h-dp(getContext(),3),dp(getContext(),6),dp(getContext(),6),p);p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xffe8eef4);c.drawRoundRect(dp(getContext(),5),0,w-dp(getContext(),5),dp(getContext(),9),dp(getContext(),5),dp(getContext(),5),p);}}
    private static final class DoorLeafView extends View{private final boolean left;private final android.graphics.Paint p=new android.graphics.Paint(3);DoorLeafView(Context c,boolean left){super(c);this.left=left;}protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();p.setShader(new android.graphics.LinearGradient(0,0,w,h,new int[]{0xffbd3b36,0xff771e2c,0xff4b1729},null,android.graphics.Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),1));p.setColor(0x99f4a65e);for(int x=dp(getContext(),6);x<w;x+=dp(getContext(),8))c.drawLine(x,0,x,h,p);p.setStrokeWidth(dp(getContext(),3));p.setColor(0xffffd27a);c.drawRect(dp(getContext(),2),dp(getContext(),2),w-dp(getContext(),2),h-dp(getContext(),2),p);p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xff4b1727);c.drawRect(0,h*.23f,w,h*.28f,p);c.drawRect(0,h*.72f,w,h*.77f,p);p.setColor(0xffffc45d);float bar=left?w-dp(getContext(),12):dp(getContext(),12);p.setStrokeWidth(dp(getContext(),3));c.drawLine(bar,h*.15f,bar,h*.85f,p);c.drawCircle(bar,h*.35f,dp(getContext(),3),p);c.drawCircle(bar,h*.65f,dp(getContext(),3),p);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(dp(getContext(),11));p.setColor(0xfff6d16e);c.drawText("Ж",w*.5f,h*.58f,p);p.setStyle(android.graphics.Paint.Style.FILL);}}
    private static void playOpeningSound(Activity a){try{if(openingPlayer!=null){openingPlayer.release();openingPlayer=null;}openingPlayer=MediaPlayer.create(a,R.raw.container_open);if(openingPlayer!=null){MediaPlayer current=openingPlayer;current.setOnCompletionListener(mp->{mp.release();if(openingPlayer==mp)openingPlayer=null;});current.start();}}catch(Exception ignored){if(openingPlayer!=null){try{openingPlayer.release();}catch(Exception ignored2){}openingPlayer=null;}}}
    private static void announcePrize(Activity a,String message){try{a.getWindow().getDecorView().announceForAccessibility(message);final TextToSpeech[] voice=new TextToSpeech[1];voice[0]=new TextToSpeech(a,status->{if(status==TextToSpeech.SUCCESS){int lang=voice[0].setLanguage(new Locale("ru","RU"));if(lang!=TextToSpeech.LANG_MISSING_DATA&&lang!=TextToSpeech.LANG_NOT_SUPPORTED)voice[0].speak(message,TextToSpeech.QUEUE_FLUSH,null);}});new Handler(Looper.getMainLooper()).postDelayed(()->{if(voice[0]!=null){voice[0].stop();voice[0].shutdown();}},18000);}catch(Exception ignored){}}
    private static final class TuningOverlayView extends View{
        private final android.graphics.Paint p=new android.graphics.Paint(3);private final String tuning,vinyl;
        TuningOverlayView(Context c,String tuning,String vinyl){super(c);this.tuning=tuning;this.vinyl=vinyl;setLayerType(View.LAYER_TYPE_HARDWARE,null);}
        protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();
            p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xe8131821);android.graphics.Path lip=new android.graphics.Path();lip.moveTo(w*.28f,h*.77f);lip.lineTo(w*.48f,h*.78f);lip.lineTo(w*.58f,h*.83f);lip.lineTo(w*.39f,h*.84f);lip.close();c.drawPath(lip,p);
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),2));p.setColor(0xffffc45d);c.drawPath(lip,p);p.setStrokeWidth(dp(getContext(),3));p.setColor(0xffed3158);c.drawLine(w*.48f,h*.82f,w*.72f,h*.79f,p);
            if(!"Без винила".equals(vinyl)){int color=vinyl.contains("циан")?0xff55e9f4:vinyl.contains("жёлтый")?0xffffd247:vinyl.contains("VIP")?0xffd56dff:0xfff34474;p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(color);android.graphics.Path decal=new android.graphics.Path();decal.moveTo(w*.50f,h*.60f);decal.lineTo(w*.58f,h*.58f);decal.lineTo(w*.66f,h*.70f);decal.lineTo(w*.58f,h*.72f);decal.close();c.drawPath(decal,p);p.setColor(0x99ffffff);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),1));c.drawPath(decal,p);}
            p.setStyle(android.graphics.Paint.Style.FILL);
        }
    }
    private static final class HeadlightView extends View{private final android.graphics.Paint p=new android.graphics.Paint(3);HeadlightView(Context c){super(c);setLayerType(View.LAYER_TYPE_HARDWARE,null);}protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),y=h*.70f;android.graphics.Path l=new android.graphics.Path();l.moveTo(w*.37f,y);l.lineTo(w*.04f,h);l.lineTo(w*.51f,h);l.close();p.setShader(new android.graphics.LinearGradient(w*.38f,y,w*.31f,h,new int[]{0x88fff2ae,0x33fff2ae,0x00fff2ae},null,android.graphics.Shader.TileMode.CLAMP));c.drawPath(l,p);android.graphics.Path r=new android.graphics.Path();r.moveTo(w*.53f,y);r.lineTo(w*.48f,h);r.lineTo(w*.95f,h);r.close();p.setShader(new android.graphics.LinearGradient(w*.54f,y,w*.63f,h,new int[]{0x88fff2ae,0x33fff2ae,0x00fff2ae},null,android.graphics.Shader.TileMode.CLAMP));c.drawPath(r,p);p.setShader(null);p.setColor(0xaafff3b4);p.setShadowLayer(dp(getContext(),12),0,0,0xffffd66f);c.drawCircle(w*.37f,y,dp(getContext(),8),p);c.drawCircle(w*.53f,y,dp(getContext(),8),p);p.clearShadowLayer();}}
    private static final class BeamView extends View{private final android.graphics.Paint p=new android.graphics.Paint(3);BeamView(Context c){super(c);}protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();android.graphics.Path a=new android.graphics.Path();a.moveTo(w*.22f,h*.05f);a.lineTo(w*.0f,h);a.lineTo(w*.55f,h);a.close();p.setShader(new android.graphics.LinearGradient(w*.25f,0,w*.35f,h,new int[]{0x99fff2ae,0x22fff2ae,0x00fff2ae},null,android.graphics.Shader.TileMode.CLAMP));c.drawPath(a,p);android.graphics.Path b=new android.graphics.Path();b.moveTo(w*.78f,h*.05f);b.lineTo(w*.45f,h);b.lineTo(w,h);b.close();p.setShader(new android.graphics.LinearGradient(w*.75f,0,w*.65f,h,new int[]{0x99fff2ae,0x22fff2ae,0x00fff2ae},null,android.graphics.Shader.TileMode.CLAMP));c.drawPath(b,p);p.setShader(null);}}
    private static JSONArray readInventory(Context c){try{return new JSONArray(c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(INVENTORY_KEY,"[]"));}catch(Exception e){return new JSONArray();}}
    private static void writeInventory(Context c,JSONArray a){c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(INVENTORY_KEY,a.toString()).apply();}
    private static void saveItem(Context c,Item item){JSONArray a=readInventory(c);a.put(item.json());writeInventory(c,a);}
    private static void removeItem(Context c,String id){JSONArray a=readInventory(c),b=new JSONArray();for(int i=0;i<a.length();i++){JSONObject j=a.optJSONObject(i);if(j!=null&&!id.equals(j.optString("id")))b.put(j);}writeInventory(c,b);}
    public static void showInventory(Activity a,Wallet wallet){
        Dialog d=new Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen);Window w=d.getWindow();LinearLayout root=col(a);root.setBackgroundColor(BG);pad(a,root,18,24,18,20);ScrollView sc=new ScrollView(a);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));LinearLayout list=col(a);sc.addView(list);TextView back=text(a,"‹  ПРОФИЛЬ",15,CYAN,true);back.setOnClickListener(v->d.dismiss());addLine(list,back,0);TextView title=text(a,"МОИ ПРИЗЫ",24,GOLD,true);title.setGravity(Gravity.CENTER);addLine(list,title,4);TextView sub=text(a,"Транспорт и техника из «Жухлых контейнеров»",13,MUTED,false);sub.setGravity(Gravity.CENTER);addLine(list,sub,4);TextView balance=text(a,balanceText(wallet),15,WHITE,true);addLine(list,balance,16);
        JSONArray data=readInventory(a);if(data.length()==0){LinearLayout empty=panel(a,new int[]{0xff172c3c,0xff26152b},0xff60d5e5);TextView t=text(a,"Инвентарь пока пуст. Открой контейнер и сохрани выпавший приз.",15,WHITE,false);t.setGravity(Gravity.CENTER);addLine(empty,t,4);addLine(list,empty,14);}else{for(int i=data.length()-1;i>=0;i--){JSONObject j=data.optJSONObject(i);if(j==null)continue;Item item=Item.from(j);LinearLayout p=panel(a,new int[]{0xff172c3c,0xff22172f},0xff45baca);LinearLayout r=row(a);FrameLayout car=prizeArt(a,item,116,88);r.addView(car,new LinearLayout.LayoutParams(dp(a,116),dp(a,88)));LinearLayout info=col(a);pad(a,info,10,0,0,0);TextView nm=text(a,item.name,16,WHITE,true);addLine(info,nm,0);addLine(info,text(a,item.category+" · "+itemCondition(item),12,CYAN,false),4);addLine(info,text(a,"Оценка "+rub(item.price),14,GOLD,true),4);r.addView(info,new LinearLayout.LayoutParams(0,-2,1));addLine(p,r,0);addLine(p,text(a,"Куплен: "+item.city+", "+item.boughtFrom,11,MUTED,false),9);addLine(p,text(a,"Маршрут: "+item.route,11,MUTED,false),4);TextView sell=action(a,"ПРОДАТЬ БАНКУ  ·  "+rub(item.price),new int[]{0xffffd974,0xffd58a32},0xffffedaa,()->{});addLine(p,sell,10);sell.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("Продать приз?").setMessage(item.name+" будет продан банку за "+rub(item.price)+".\nПрибыль/убыток относительно ставки будет "+(item.price>=a.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getLong("last_bet",MIN_BET)?"плюс ":"минус ")+rub(Math.abs(item.price-a.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getLong("last_bet",MIN_BET)))+".").setNegativeButton("Оставить",null).setPositiveButton("Продать",(dialog,which)->{removeItem(a,item.id);wallet.credit(item.price);renderInventory(a,wallet,d,root);}).show());addLine(list,p,12);}}
        TextView note=text(a,"Демо-инвентарь хранится локально на устройстве. История покупки и перевозки создана для игры, это не реальная VIN-проверка.",11,MUTED,false);addLine(root,note,10);d.setContentView(root);if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(-1,-1);w.setStatusBarColor(BG);w.setNavigationBarColor(BG);}d.show();if(w!=null)w.setLayout(-1,-1);
    }
    private static void renderInventory(Activity a,Wallet wallet,Dialog d,LinearLayout root){d.dismiss();showInventory(a,wallet);}
}
