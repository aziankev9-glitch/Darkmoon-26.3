package ru.zhukhly.bank;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Local, password-gated controls for the bank's fictional balances. */
final class BankAdmin {
    private static final String DEMO_PIN="7777";
    private final MainActivity a;
    private Dialog active;
    private boolean authorized, refreshOnResume;
    BankAdmin(MainActivity activity){a=activity;}

    void open(){
        close();
        Dialog d=new Dialog(a);
        active=d;
        LinearLayout shell=column();pad(shell,20,20,20,18);
        shell.setBackground(border(a.PANEL,26));
        header(shell,"Вход в админ-панель",()->d.dismiss());
        TextView mark=text("Ж",34, BankAppearance.onColor(a.RED),true);
        mark.setGravity(Gravity.CENTER);mark.setBackground(a.shape(a.RED,18));
        LinearLayout.LayoutParams markLp=new LinearLayout.LayoutParams(dp(64),dp(64));markLp.gravity=Gravity.CENTER;markLp.topMargin=dp(12);markLp.bottomMargin=dp(15);shell.addView(mark,markLp);
        TextView desc=text("Управление виртуальными средствами",14,a.MUTED,false);desc.setGravity(Gravity.CENTER);add(shell,desc);gap(shell,14);
        EditText pin=input("PIN администратора",false);pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);pin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});pin.setGravity(Gravity.CENTER);pin.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);add(shell,pin);
        gap(shell,14);
        Runnable verify=()->{
            if(active!=d)return;
            if(!DEMO_PIN.equals(pin.getText().toString())){pin.setError("Неверный PIN");pin.setText("");return;}
            hideKeyboard(pin);d.dismiss();authorized=true;panel();
        };
        action(shell,"Войти",verify);
        pin.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){verify.run();return true;}return false;});
        d.setContentView(shell);d.setCanceledOnTouchOutside(true);
        d.setOnDismissListener(x->{if(active==d){active=null;authorized=false;}});
        show(d,false);pin.requestFocus();
        if(d.getWindow()!=null)d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private void panel(){
        if(!authorized)return;
        final Dialog d=new Dialog(a);active=d;
        LinearLayout shell=column();pad(shell,16,12,16,12);shell.setBackground(border(a.BG,25));
        header(shell,"Админ-панель",()->d.dismiss());
        ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout list=column();pad(list,2,6,2,12);scroll.addView(list);
        LinearLayout hero=card(list);
        TextView label=text("Ж  /  УПРАВЛЕНИЕ",12,a.appearance.accentText(),true);add(hero,label);
        gap(hero,7);add(hero,text("Виртуальные средства",24,a.WHITE,true));gap(hero,5);add(hero,text("Начисления пополняют существующий баланс. Реальные платежи не выполняются.",13,a.MUTED,false));

        LinearLayout rubCard=card(list);add(rubCard,text("Рублёвые карты",19,a.WHITE,true));gap(rubCard,5);
        add(rubCard,text("Куда зачислить средства",12,a.MUTED,false));gap(rubCard,7);
        Spinner cards=new Spinner(a);cards.setBackground(a.shape(a.BG,12));pad(cards,10,5,10,5);
        int count=3+Math.max(0,Math.min(a.extraCards,a.extraBalances.length));
        String[] names=new String[count];for(int i=0;i<count;i++)names[i]=a.cardTitle(i);
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(a,android.R.layout.simple_spinner_item,names){
            @Override public View getView(int p,View old,android.view.ViewGroup parent){TextView t=(TextView)super.getView(p,old,parent);t.setTextColor(a.WHITE);t.setTextSize(15*a.appearance.textScale());return t;}
            @Override public View getDropDownView(int p,View old,android.view.ViewGroup parent){TextView t=(TextView)super.getDropDownView(p,old,parent);t.setTextColor(a.WHITE);t.setBackgroundColor(a.PANEL);pad(t,14,13,14,13);return t;}
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);cards.setAdapter(adapter);cards.setPopupBackgroundDrawable(a.shape(a.PANEL,12));add(rubCard,cards);gap(rubCard,9);
        TextView rubBalance=text("",14,a.appearance.accentText(),true);add(rubCard,rubBalance);
        Runnable refreshRub=()->{int id=Math.max(0,cards.getSelectedItemPosition());rubBalance.setText("Доступно: "+a.rub(a.cardBalance(id)));};
        cards.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){refreshRub.run();}public void onNothingSelected(AdapterView<?> p){}});refreshRub.run();
        gap(rubCard,9);EditText rub=input("Сумма в ₽",true);add(rubCard,rub);gap(rubCard,10);
        action(rubCard,"Выдать рубли",()->{
            if(!canGrant(d))return;
            int id=cards.getSelectedItemPosition();if(id<0||id>=3+a.extraCards||id>=3+a.extraBalances.length){rub.setError("Выберите карту");return;}
            try{
                BigDecimal amount=parseMoney(rub.getText().toString());double updated=nextBalance(a.cardBalance(id),amount);
                if(id==0)a.balance=updated;else if(id==1)a.salaryBalance=updated;else if(id==2)a.creditAvailable=updated;else a.extraBalances[id-3]=updated;
                a.history.add(0,"Админ · начисление +"+a.rub(amount.doubleValue())+" · "+a.cardTitle(id));a.save();
                refreshRub.run();complete(rub,"Начислено "+a.rub(amount.doubleValue())+" · "+a.cardTitle(id));
            }catch(RuntimeException e){rub.setError("Проверь сумму: больше нуля, до двух знаков после запятой");}
        });

        LinearLayout foreign=card(list);add(foreign,text("Зарубежный счёт",19,a.WHITE,true));gap(foreign,5);
        TextView usdBalance=text(usd(a.dollarBalance),19,a.appearance.accentText(),true);add(foreign,usdBalance);gap(foreign,10);
        EditText usdInput=input("Сумма в USD",true);add(foreign,usdInput);gap(foreign,10);
        action(foreign,"Выдать доллары",()->{
            if(!canGrant(d))return;
            try{
                BigDecimal amount=parseMoney(usdInput.getText().toString());a.dollarBalance=nextBalance(a.dollarBalance,amount);
                a.history.add(0,"Админ · начисление "+usd(amount.doubleValue())+" · зарубежный счёт");a.save();usdBalance.setText(usd(a.dollarBalance));complete(usdInput,"Начислено "+usd(amount.doubleValue()));
            }catch(RuntimeException e){usdInput.setError("Проверь сумму: больше нуля, до двух знаков после запятой");}
        });

        LinearLayout coins=card(list);add(coins,text("Жухлый Койн",19,a.WHITE,true));gap(coins,5);
        TextView coinBalance=text(coinLabel(),19,a.appearance.accentText(),true);add(coins,coinBalance);gap(coins,10);
        EditText coinInput=input("Количество койнов",false);add(coins,coinInput);gap(coins,10);
        action(coins,"Выдать Жухлый Койн",()->{
            if(!canGrant(d))return;
            try{
                long countCoins=parseCoins(coinInput.getText().toString());
                long next=Math.addExact(a.coinBalance(),countCoins);if(next<0)throw new IllegalArgumentException();
                if(!a.getPreferences(0).edit().putLong("coinWallet",next).commit()){coinInput.setError("Не удалось сохранить начисление");return;}
                a.history.add(0,"Админ · начисление +"+countCoins+" ЖКОЙН");a.save();
                coinBalance.setText(coinLabel());complete(coinInput,"Начислено "+countCoins+" ЖКОЙН");
            }catch(RuntimeException e){coinInput.setError("Введите положительное целое количество");}
        });
        d.setContentView(shell);d.setCanceledOnTouchOutside(false);
        d.setOnDismissListener(x->{if(active==d){active=null;authorized=false;if(!a.isFinishing()&&!a.isDestroyed())a.show("Профиль");}});
        show(d,true);
    }
    private boolean canGrant(Dialog d){return authorized&&active==d&&d.isShowing();}
    void suspend(){refreshOnResume=authorized;close();}
    void resume(){if(refreshOnResume){refreshOnResume=false;if(!a.isFinishing()&&!a.isDestroyed())a.show("Профиль");}}
    void close(){authorized=false;Dialog d=active;active=null;if(d!=null&&d.isShowing())d.dismiss();}
    private String coinLabel(){return String.format(new Locale("ru","RU"),"%,d ЖКОЙН",a.coinBalance());}
    private String usd(double amount){return String.format(Locale.US,"$ %,.2f",amount);}
    static BigDecimal parseMoney(String raw){
        String n=raw.trim().replace(',','.');
        if(n.length()>24||!n.matches("[0-9]+(?:\\.[0-9]{0,2})?"))throw new IllegalArgumentException();
        BigDecimal value=new BigDecimal(n);if(value.signum()<=0)throw new IllegalArgumentException();return value.setScale(2);
    }
    static long parseCoins(String raw){
        String n=raw.trim();if(n.length()>19||!n.matches("[0-9]+"))throw new IllegalArgumentException();
        long value=Long.parseLong(n);if(value<=0)throw new IllegalArgumentException();return value;
    }
    static double nextBalance(double old,BigDecimal grant){
        if(!Double.isFinite(old)||grant.signum()<=0)throw new IllegalArgumentException();
        BigDecimal total=BigDecimal.valueOf(old).setScale(2,RoundingMode.HALF_UP).add(grant);
        double value=total.doubleValue();
        if(!Double.isFinite(value)||value<=old||BigDecimal.valueOf(value).setScale(2,RoundingMode.HALF_UP).compareTo(total)!=0)throw new IllegalArgumentException();
        return value;
    }
    private void complete(EditText input,String message){hideKeyboard(input);input.setText("");input.clearFocus();Toast.makeText(a,message,Toast.LENGTH_LONG).show();}
    private void hideKeyboard(View view){InputMethodManager manager=(InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE);if(manager!=null)manager.hideSoftInputFromWindow(view.getWindowToken(),0);}
    private int dp(int n){return a.dp(n);}
    private void pad(View v,int l,int t,int r,int b){a.pad(v,l,t,r,b);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
    private void add(LinearLayout l,View v){a.add(l,v);}
    private TextView text(String t,int size,int color,boolean bold){return a.txt(t,size,color,bold);}
    private GradientDrawable border(int color,int radius){GradientDrawable b=a.shape(color,radius);b.setStroke(dp(1),BankAppearance.blend(a.PANEL,a.RED,.27f));return b;}
    private void gap(LinearLayout l,int n){l.addView(new View(a),new LinearLayout.LayoutParams(1,dp(n)));}
    private LinearLayout card(LinearLayout l){LinearLayout c=column();pad(c,15,15,15,15);c.setBackground(border(a.PANEL,20));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);l.addView(c,p);return c;}
    private void header(LinearLayout parent,String title,Runnable close){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setOrientation(0);TextView t=text(title,22,a.WHITE,true);row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        TextView cross=text("×",29,a.WHITE,true);cross.setGravity(Gravity.CENTER);cross.setBackground(a.shape(a.PANEL,13));row.addView(cross,new LinearLayout.LayoutParams(dp(45),dp(45)));cross.setContentDescription("Закрыть админ-панель");cross.setOnClickListener(v->close.run());add(parent,row);gap(parent,10);
    }
    private EditText input(String hint,boolean decimal){EditText e=new EditText(a);e.setSingleLine(true);e.setInputType(InputType.TYPE_CLASS_NUMBER|(decimal?InputType.TYPE_NUMBER_FLAG_DECIMAL:0));e.setTextColor(a.WHITE);e.setHintTextColor(a.MUTED);e.setTextSize(16*a.appearance.textScale());e.setHint(hint);e.setBackground(border(a.BG,12));pad(e,12,11,12,11);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(decimal?24:19)});return e;}
    private void action(LinearLayout l,String label,Runnable run){TextView v=text(label,15,BankAppearance.onColor(a.RED),true);v.setGravity(Gravity.CENTER);pad(v,12,14,12,14);v.setBackground(a.shape(a.RED,13));add(l,v);v.setOnClickListener(x->run.run());}
    private void show(Dialog d,boolean large){d.show();Window w=d.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(a.getResources().getDisplayMetrics().widthPixels-dp(24),large?(int)(a.getResources().getDisplayMetrics().heightPixels*.86f):-2);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);}}
}
