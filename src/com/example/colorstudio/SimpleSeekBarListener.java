package com.example.colorstudio;

import android.widget.SeekBar;

/** 只关心进度变化的 SeekBar 监听器 */
public abstract class SimpleSeekBarListener implements SeekBar.OnSeekBarChangeListener {
    public abstract void onChanged(int progress);
    @Override public void onProgressChanged(SeekBar seekBar,int progress,boolean fromUser){ if (fromUser) onChanged(progress); }
    @Override public void onStartTrackingTouch(SeekBar seekBar){}
    @Override public void onStopTrackingTouch(SeekBar seekBar){}
}
