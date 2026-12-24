package com.seriousandroid;

import android.os.Bundle;
import android.content.Intent;
import com.seriousandroid.input.ControllerMonitorActivity;
import android.preference.CheckBoxPreference;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceFragment;
import android.preference.PreferenceGroup;
import android.preference.PreferenceScreen;
import android.preference.ListPreference;
import android.app.AlertDialog;
import android.widget.Toast;
import android.content.SharedPreferences;
import com.seriousandroid.input.ControllerProfileActivity;
import com.seriousandroid.graphics.GraphicsPresets;
import com.seriousandroid.graphics.PerformanceEvaluator;
import java.util.List;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.MenuItem;
import com.seriousandroid.ui.PortNavigation;

public abstract class SettingsActivity extends PreferenceActivity {
    public static final class Tfe extends SettingsActivity {
        @Override protected GameVariant variant() { return GameVariant.TFE; }
    }
    public static final class Tse extends SettingsActivity {
        @Override protected GameVariant variant() { return GameVariant.TSE; }
    }
    protected abstract GameVariant variant();
    private final PortNavigation navigation = new PortNavigation();

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		GameRuntime.select(variant());
        super.onCreate(savedInstanceState);
        setTitle(getString(R.string.port_settings) + " — " + variant().title);
		if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        if (savedInstanceState == null) getFragmentManager().beginTransaction()
                .replace(android.R.id.content, new MyPreferenceFragment()).commit();
	}

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return navigation.key(event, super::dispatchKeyEvent);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return navigation.motion(event, super::dispatchKeyEvent) || super.dispatchGenericMotionEvent(event);
    }

    public static class MyPreferenceFragment extends PreferenceFragment {
        private Preference preset,cap,benchmark;
        private SharedPreferences prefs(){return GameRuntime.preferences(getActivity());}
        private Preference add(PreferenceGroup category,int title,int summary,Runnable action){Preference p=new Preference(getActivity());p.setTitle(title);p.setSummary(summary);p.setOnPreferenceClickListener(v->{action.run();return true;});category.addPreference(p);return p;}
        private void message(String message){Toast.makeText(getActivity(),message,Toast.LENGTH_LONG).show();}
        private void refreshNewSettings(){
            if(preset==null)return;
            try{GraphicsPresets.Preset p=GraphicsPresets.find(getActivity(),prefs().getString("port_preset","custom"));preset.setSummary(p==null?getString(R.string.gfx_presets_help):p.label(getActivity()));}catch(Exception e){preset.setSummary(R.string.gfx_presets_help);}
            int fps=prefs().getInt("port_fps_limit",0);cap.setSummary(fps==0?getString(R.string.gfx_cap_help):fps+" FPS");
            benchmark.setSummary(PerformanceEvaluator.result(getActivity()));
        }
        @Override public void onResume(){super.onResume();refreshNewSettings();}
        private void choosePreset(){
            try{List<GraphicsPresets.Preset> list=GraphicsPresets.load(getActivity());String[] labels=new String[list.size()];for(int i=0;i<labels.length;i++)labels[i]=list.get(i).label(getActivity());
                new AlertDialog.Builder(getActivity()).setTitle(R.string.gfx_presets).setItems(labels,(d,w)->applyPreset(list.get(w))).setNegativeButton(android.R.string.cancel,null).show();
            }catch(Exception e){message(e.toString());}
        }
        private void applyPreset(GraphicsPresets.Preset p){
            if(PerformanceEvaluator.running())PerformanceEvaluator.cancel();
            p.apply(prefs());ListPreference resolution=(ListPreference)findPreference("scale_FactorSet");if(resolution!=null)resolution.setValue(p.scale);
            refreshNewSettings();message(getString(R.string.gfx_applied));
        }
        private void chooseCap(){int[] limits={30,60,90,120,500};String[] labels={"30 FPS","60 FPS","90 FPS","120 FPS","500 FPS"};new AlertDialog.Builder(getActivity()).setTitle(R.string.gfx_cap).setItems(labels,(d,w)->{
            PerformanceEvaluator.cancel();prefs().edit().putInt("port_fps_limit",limits[w]).putString("port_preset","custom").apply();refreshNewSettings();}).show();}
        private void benchmarkDialog(){
            if(PerformanceEvaluator.running()){new AlertDialog.Builder(getActivity()).setMessage(PerformanceEvaluator.result(getActivity())).setPositiveButton(android.R.string.ok,null).setNeutralButton(R.string.gfx_cancel_test,(d,w)->{PerformanceEvaluator.cancel();refreshNewSettings();}).show();return;}
            final int cap=prefs().getInt("port_fps_limit",0); final int target=cap==30?30:60; // Los umbrales actuales del motor son 30 y 60 FPS.
            new AlertDialog.Builder(getActivity()).setTitle(R.string.gfx_evaluator).setMessage(getString(R.string.gfx_test_explain,target)+"\n\n"+PerformanceEvaluator.result(getActivity()))
                .setPositiveButton(R.string.gfx_start_test,(d,w)->{PerformanceEvaluator.arm(getActivity(),target);refreshNewSettings();message(getString(R.string.gfx_test_armed));})
                .setNegativeButton(android.R.string.cancel,null).show();
        }
        private void applyRecommendation(){try{GraphicsPresets.Preset p=GraphicsPresets.find(getActivity(),PerformanceEvaluator.recommended(getActivity()));if(p==null){message(getString(R.string.gfx_keep));return;}
                new AlertDialog.Builder(getActivity()).setMessage(p.label(getActivity())).setPositiveButton(android.R.string.ok,(d,w)->applyPreset(p)).setNegativeButton(android.R.string.cancel,null).show();
            }catch(Exception e){message(e.toString());}}
		@Override
		public void onCreate(final Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			getPreferenceManager().setSharedPreferencesName(GameRuntime.current().preferencesName());
            addPreferencesFromResource(R.xml.preferences);

            PreferenceGroup controllers = (PreferenceGroup)findPreference("group_controller");
            add(controllers, R.string.controller_profiles, R.string.profile_capture_hint, () ->
                    startActivity(new Intent(getActivity(), ControllerProfileActivity.class))).setOrder(-200);
            add((PreferenceGroup)findPreference("group_diagnostic"), R.string.input_monitor_title, R.string.input_monitor_summary, () ->
                    startActivity(new Intent(getActivity(), ControllerMonitorActivity.class))).setOrder(100);
            Preference netricsa = new Preference(getActivity());
            netricsa.setTitle(R.string.netricsa_controls); netricsa.setSummary(R.string.netricsa_controls_help);
            netricsa.setOnPreferenceClickListener(v->{new AlertDialog.Builder(getActivity()).setTitle(R.string.netricsa_controls)
                .setMessage(R.string.netricsa_controls_help).setPositiveButton(android.R.string.ok,null).show();return true;});
            controllers.addPreference(netricsa);
            PreferenceGroup graphics = (PreferenceGroup)findPreference("group_graphics");
            preset = add(graphics,R.string.gfx_presets,R.string.gfx_presets_help,this::choosePreset);preset.setOrder(-100);
            cap = add(graphics,R.string.gfx_cap,R.string.gfx_cap_help,this::chooseCap);
            benchmark = add(graphics,R.string.gfx_evaluator,R.string.gfx_evaluator_help,this::benchmarkDialog);
            add(graphics,R.string.gfx_apply_recommendation,R.string.gfx_apply_recommendation_help,this::applyRecommendation);
            Preference touchEditor = findPreference("touch_edit");
            touchEditor.setOnPreferenceClickListener(v -> {
                prefs().edit().putBoolean("touch_edit_pending",true).apply();
                message(getString(R.string.touch_edit_requested));
                getActivity().finish(); return true;
            });
            PreferenceScreen project = getPreferenceManager().createPreferenceScreen(getActivity());
            project.setTitle(R.string.project_about);
            project.setSummary(R.string.ui_about_help);
            project.setOrder(1000);
            getPreferenceScreen().addPreference(project);
            Preference version = new Preference(getActivity()); version.setTitle(R.string.port_version);
            version.setSummary(BuildConfig.VERSION_NAME); version.setSelectable(false); project.addPreference(version);
            Preference repository = add(project, R.string.project_github, R.string.project_about, () -> ProjectLinks.open(getActivity()));
            repository.setSummary(ProjectLinks.GITHUB);
            final Preference scalePref = findPreference("scale_FactorSet");
            if (scalePref != null) scalePref.setOnPreferenceChangeListener((preference,value) -> {
                PerformanceEvaluator.cancel();
                prefs().edit().putString("port_preset","custom").remove("port_pending_preset").apply();
                refreshNewSettings(); return true;
            });

			final CheckBoxPreference useGyroscope = (CheckBoxPreference) findPreference("use_gyroscope");
			final Preference gyroSensibility = findPreference("gyro_sensibility");
			final CheckBoxPreference useAimAssist = (CheckBoxPreference) findPreference("useAimAssist");
			final Preference autoAimSens = findPreference("autoAimSens");
			final CheckBoxPreference useVolumeKeys = (CheckBoxPreference) findPreference("useVolumeKeys");
			final Preference volumeUpAction = findPreference("volumeUpAction");
			final Preference volumeDownAction = findPreference("volumeDownAction");
			
			if (useGyroscope != null && gyroSensibility != null) {
				gyroSensibility.setEnabled(useGyroscope.isChecked());
				useGyroscope.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
					@Override
					public boolean onPreferenceChange(Preference preference, Object newValue) {
						gyroSensibility.setEnabled((Boolean) newValue);
						return true;
					}
				});
			}
			
			if (useAimAssist != null && autoAimSens != null) {
				autoAimSens.setEnabled(useAimAssist.isChecked());
				useAimAssist.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
					@Override
					public boolean onPreferenceChange(Preference preference, Object newValue) {
						autoAimSens.setEnabled((Boolean) newValue);
						return true;
					}
				});
			}
			
			if (useVolumeKeys != null) {
				volumeUpAction.setEnabled(useVolumeKeys.isChecked());
				volumeDownAction.setEnabled(useVolumeKeys.isChecked());
				useVolumeKeys.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
					@Override
					public boolean onPreferenceChange(Preference preference, Object newValue) {
						volumeUpAction.setEnabled((Boolean) newValue);
						volumeDownAction.setEnabled((Boolean) newValue);
						return true;
					}
				});
			}
		}
	}
}
