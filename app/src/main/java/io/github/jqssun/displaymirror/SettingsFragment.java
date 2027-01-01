package io.github.jqssun.displaymirror;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import io.github.jqssun.displaymirror.dialog.DisplayFlagsDialog;
import io.github.jqssun.displaymirror.job.AcquireShizuku;
import io.github.jqssun.displaymirror.job.ExitAll;
import io.github.jqssun.displaymirror.shizuku.ShizukuUtils;
import io.github.jqssun.displaymirror.sunshine.SunshineHost;
import io.github.jqssun.displaymirror.sunshine.SunshineMouse;

/** Advanced screen: permissions and every setting the profiles don't need. */
public class SettingsFragment extends Fragment {
  // useless without Shizuku
  private static final int[] SHIZUKU_CONTROLS = {
    R.id.trusted_display_checkbox,
    R.id.auto_match_aspect_ratio_checkbox,
    R.id.prevent_auto_lock_checkbox,
    R.id.use_global_audio_capture_checkbox,
    R.id.display_flags_btn,
  };

  private SharedPreferences preferences;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_settings, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    preferences = requireContext().getSharedPreferences(Pref.PREF_NAME, Context.MODE_PRIVATE);
    _bindSwitches(view);
    _initPermissions(view);
    _initButtons(view);
    _initAbout(view);
    State.uiState.observe(getViewLifecycleOwner(), state -> _updateTouchscreen(view));
  }

  @Override
  public void onResume() {
    super.onResume();
    _updatePermissions(requireView());
    _updateTouchscreen(requireView());
  }

  private void _bindSwitches(View view) {
    _bindSwitch(
        view, R.id.trusted_display_checkbox, Pref.KEY_TRUSTED_DISPLAY, Pref.getTrustedDisplay());
    _bindSwitch(view, R.id.mirror_only_checkbox, Pref.KEY_MIRROR_ONLY, Pref.getMirrorOnly());
    _bindSwitch(
        view,
        R.id.rotate_with_content_checkbox,
        Pref.KEY_ROTATE_WITH_CONTENT,
        Pref.getRotateWithContent());
    _bindSwitch(
        view,
        R.id.crop_black_borders_checkbox,
        Pref.KEY_CROP_BLACK_BORDERS,
        Pref.getCropBlackBorders());
    _bindSwitch(
        view,
        R.id.auto_match_aspect_ratio_checkbox,
        Pref.KEY_AUTO_MATCH_ASPECT_RATIO,
        Pref.getAutoMatchAspectRatio());
    _bindSwitch(
        view,
        R.id.prevent_auto_lock_checkbox,
        Pref.KEY_PREVENT_AUTO_LOCK,
        Pref.getPreventAutoLock());
    _bindSwitch(
        view,
        R.id.use_global_audio_capture_checkbox,
        Pref.KEY_USE_GLOBAL_AUDIO_CAPTURE,
        Pref.getUseGlobalAudioCapture());
  }

  private void _bindSwitch(View view, int id, String key, boolean checked) {
    MaterialSwitch toggle = view.findViewById(id);
    // a restored view state could undo a profile change
    toggle.setSaveEnabled(false);
    toggle.setOnCheckedChangeListener(null);
    toggle.setChecked(checked);
    toggle.setOnCheckedChangeListener(
        (b, isChecked) -> preferences.edit().putBoolean(key, isChecked).apply());
  }

  private void _initPermissions(View view) {
    view.findViewById(R.id.shizuku_permission_btn)
        .setOnClickListener(v -> State.startNewJob(State.MODE_UTILITY, new AcquireShizuku()));
    view.findViewById(R.id.overlay_permission_btn)
        .setOnClickListener(
            v ->
                startActivity(
                    new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + requireContext().getPackageName()))));
  }

  private void _updatePermissions(View view) {
    TextView shizukuStatus = view.findViewById(R.id.shizuku_status);
    boolean started = ShizukuUtils.hasShizukuStarted();
    boolean authorized = ShizukuUtils.hasPermission();
    if (!started) {
      shizukuStatus.setText(R.string.status_not_started);
    } else {
      shizukuStatus.setText(
          getString(
              authorized
                  ? R.string.status_authorized_server
                  : R.string.status_started_not_authorized_server,
              ShizukuUtils.getServerUid()));
    }
    view.findViewById(R.id.shizuku_permission_btn)
        .setVisibility(started && !authorized ? View.VISIBLE : View.GONE);
    view.findViewById(R.id.shizuku_note).setVisibility(authorized ? View.GONE : View.VISIBLE);
    for (int id : SHIZUKU_CONTROLS) {
      view.findViewById(id).setEnabled(authorized);
    }

    boolean overlay = Settings.canDrawOverlays(requireContext());
    ((TextView) view.findViewById(R.id.overlay_status))
        .setText(overlay ? R.string.status_authorized : R.string.status_not_authorized);
    view.findViewById(R.id.overlay_permission_btn).setVisibility(overlay ? View.GONE : View.VISIBLE);
  }

  private void _updateTouchscreen(View view) {
    boolean available = MirrorTouchscreenBridge.getDefaultTarget() != null;
    ((TextView) view.findViewById(R.id.touchscreen_status))
        .setText(
            available
                ? R.string.touchscreen_control_desc
                : R.string.touchscreen_control_desc_unavailable);
    View row = view.findViewById(R.id.touchscreen_row);
    row.setEnabled(available);
    row.setAlpha(available ? 1f : 0.38f);
  }

  private void _initButtons(View view) {
    view.findViewById(R.id.sunshine_row)
        .setOnClickListener(
            v -> Navigation.findNavController(v).navigate(R.id.action_settings_to_sunshine));
    view.findViewById(R.id.touchscreen_row)
        .setOnClickListener(
            v -> {
              MirrorTouchscreenBridge.TargetInfo target =
                  MirrorTouchscreenBridge.getDefaultTarget();
              if (target != null) {
                startActivity(
                    MirrorTouchscreenBridge.createInternalIntent(requireContext(), target));
              }
            });
    view.findViewById(R.id.manage_system_display_settings_btn)
        .setOnClickListener(v -> ((MainActivity) requireActivity()).openExtendSettings());
    view.findViewById(R.id.display_flags_btn)
        .setOnClickListener(v -> DisplayFlagsDialog.show(requireContext()));
    view.findViewById(R.id.reset_btn).setOnClickListener(v -> _confirmReset(view));
    view.findViewById(R.id.exit_btn)
        .setOnClickListener(v -> ExitAll.execute(requireActivity(), false));
  }

  private void _confirmReset(View view) {
    TvFocus.attach(
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.reset_settings_title)
            .setMessage(R.string.reset_settings_message)
            .setPositiveButton(
                R.string.reset_settings,
                (dialog, which) -> {
                  Pref.resetUserSettings();
                  _bindSwitches(view);
                  if (SunshineHost.isRunning()) {
                    SunshineHost.updateHevcMode();
                    SunshineHost.updateWifiAwake(requireContext());
                    SunshineMouse.setShowCursor(Pref.getSunshineShowCursor());
                  }
                  Toast.makeText(
                          requireContext(), R.string.reset_settings_done, Toast.LENGTH_SHORT)
                      .show();
                })
            .setNegativeButton(R.string.cancel, null)
            .show());
  }

  private void _initAbout(View view) {
    TextView versionText = view.findViewById(R.id.version_text);
    versionText.setText(
        getString(
            R.string.version_format, BuildConfig.VERSION_NAME, android.os.Build.VERSION.RELEASE));
    _openOnClick(view, R.id.website_link, "https://github.com/jqssun/android-display-mirror");
    _openOnClick(view, R.id.fork_link, "https://github.com/cantedavid00-afk/android-display-mirror");
    _openOnClick(
        view, R.id.moonlight_link, "https://github.com/moonlight-stream/moonlight-android");
    _openOnClick(view, R.id.shizuku_btn, "https://github.com/rikkaapps/shizuku");
  }

  private void _openOnClick(View view, int id, String url) {
    view.findViewById(id)
        .setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
  }
}
