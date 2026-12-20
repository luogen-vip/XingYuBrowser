package com.luogen.xingyu;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.mozilla.geckoview.GeckoRuntime;

/** 临时骨架：验证内核依赖与打包链路。 */
public class BrowserActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView tv = new TextView(this);
        tv.setTextSize(16);
        try {
            GeckoRuntime runtime = GeckoRuntime.create(getApplicationContext());
            tv.setText("星宇浏览器\n内核就绪");
        } catch (Throwable t) {
            tv.setText("内核初始化异常：" + t);
        }
        box.addView(tv);
        setContentView(box);
    }
}
