package io.github.jqssun.displaymirror;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.transition.MaterialSharedAxis;
import io.github.jqssun.displaymirror.job.ExitAll;
import io.github.jqssun.displaymirror.sunshine.SunshineHost;
import io.github.jqssun.displaymirror.sunshine.SunshineState;
import java.util.Set;

/** Main screen: status, address, start/stop, watching another device and profiles. */
public class OverviewFragment extends Fragment {
  // the quick settings panel can turn the hotspot on without pausing the activity
  private final ViewTreeObserver.OnWindowFocusChangeListener focusListener =
      hasFocus -> {
        if (hasFocus && getView() != null) {
          _updateStatus(getView());
        }
      };

  @Override
  public void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setExitTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
    setReenterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_overview, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    view.findViewById(R.id.start_btn)
        .setOnClickListener(v -> ((MainActivity) requireActivity()).startSunshine());
    view.findViewById(R.id.watch_btn)
        .setOnClickListener(v -> ((MainActivity) requireActivity()).openClient());
    view.findViewById(R.id.stop_btn)
        .setOnClickListener(v -> ExitAll.execute(requireActivity(), true));
    view.findViewById(R.id.microphone_btn)
        .setOnClickListener(
            v ->
                startActivity(
                    new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + requireContext().getPackageName()))));

    State.uiState.observe(getViewLifecycleOwner(), state -> _updateStatus(view));
  }

  @Override
  public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
    super.onViewStateRestored(savedInstanceState);
    // after the toggle group restores its own state, so it can't re-apply an old profile
    View view = requireView();
    MaterialButtonToggleGroup group = view.findViewById(R.id.profile_group);
    group.clearOnButtonCheckedListeners();
    _updateProfile(view);
    group.addOnButtonCheckedListener(
        (g, checkedId, isChecked) -> {
          Profile profile = _profileFor(checkedId);
          if (isChecked && profile != Pref.getProfile()) {
            Pref.applyProfile(profile);
            if (SunshineHost.isRunning()) {
              SunshineHost.updateHevcMode();
              SunshineHost.updateWifiAwake(requireContext());
            }
            _updateProfileText(view, profile);
          }
        });
    _setUpGamesQuality(view);
  }

  // three columns on a tablet in landscape, so every option is visible without scrolling
  private static void _arrangeGamesQuality(LinearLayout options) {
    if (options.getResources().getConfiguration().screenWidthDp < 900) {
      return;
    }
    options.setOrientation(LinearLayout.HORIZONTAL);
    int gap = (int) (24 * options.getResources().getDisplayMetrics().density);
    for (int i = 0; i < options.getChildCount(); i++) {
      LinearLayout.LayoutParams params =
          new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
      params.setMarginEnd(i == options.getChildCount() - 1 ? 0 : gap);
      options.getChildAt(i).setLayoutParams(params);
    }
  }

  private static void _setUpGamesQuality(View view) {
    _arrangeGamesQuality(view.findViewById(R.id.games_quality));
    MaterialButtonToggleGroup resolution = view.findViewById(R.id.games_resolution);
    MaterialButtonToggleGroup fps = view.findViewById(R.id.games_fps);
    MaterialButtonToggleGroup bitrate = view.findViewById(R.id.games_bitrate);
    GamesQuality saved = Pref.getGamesQuality();
    for (MaterialButtonToggleGroup group :
        new MaterialButtonToggleGroup[] {resolution, fps, bitrate}) {
      group.clearOnButtonCheckedListeners();
    }
    resolution.check(saved.fullHd ? R.id.games_1080_btn : R.id.games_720_btn);
    fps.check(saved.highFps ? R.id.games_60_btn : R.id.games_30_btn);
    bitrate.check(saved.highBitrate ? R.id.games_20_btn : R.id.games_10_btn);
    MaterialButtonToggleGroup.OnButtonCheckedListener listener =
        (group, checkedId, isChecked) -> {
          if (isChecked) {
            Pref.setGamesQuality(
                new GamesQuality(
                    resolution.getCheckedButtonId() == R.id.games_1080_btn,
                    fps.getCheckedButtonId() == R.id.games_60_btn,
                    bitrate.getCheckedButtonId() == R.id.games_20_btn));
          }
        };
    resolution.addOnButtonCheckedListener(listener);
    fps.addOnButtonCheckedListener(listener);
    bitrate.addOnButtonCheckedListener(listener);
  }

  @Override
  public void onResume() {
    super.onResume();
    requireView().getViewTreeObserver().addOnWindowFocusChangeListener(focusListener);
    ((MainActivity) requireActivity()).refresh();
    _updateStatus(requireView());
  }

  @Override
  public void onPause() {
    super.onPause();
    requireView().getViewTreeObserver().removeOnWindowFocusChangeListener(focusListener);
  }

  private void _updateStatus(View view) {
    MirrorUiState state = State.uiState.getValue();
    String error = state == null ? null : state.errorStatusText;
    boolean running = SunshineHost.isRunning();

    int icon = R.drawable.ic_sunshine;
    String title = getString(R.string.sunshine_status_idle);
    String detail = getString(R.string.sunshine_status_idle_detail);
    if (error != null) {
      icon = R.drawable.ic_error;
      title = error;
      detail = "";
    } else if (running && SunshineHost.arePortsBusy()) {
      icon = R.drawable.ic_error;
      title = getString(R.string.status_ports_busy);
      detail = getString(R.string.status_ports_busy_detail);
    } else if (running && State.captureStopped) {
      icon = R.drawable.ic_error;
      title = getString(R.string.status_capture_stopped);
      detail = getString(R.string.status_capture_stopped_detail);
    } else if (running && SunshineState.virtualDisplay != null) {
      icon = R.drawable.ic_check_circle;
      title = getString(R.string.sunshine_status_casting);
      detail =
          getString(
              R.string.sunshine_status_casting_detail,
              SunshineState.streamWidth,
              SunshineState.streamHeight,
              SunshineState.streamFps);
    } else if (running) {
      icon = R.drawable.ic_sync;
      title = getString(R.string.sunshine_status_waiting);
      detail = getString(R.string.status_waiting_detail, Pref.getSunshineDeviceName());
    }
    ((ImageView) view.findViewById(R.id.status_icon)).setImageResource(icon);
    ((TextView) view.findViewById(R.id.status_title)).setText(title);
    TextView detailText = view.findViewById(R.id.status_detail);
    detailText.setText(detail);
    detailText.setVisibility(detail.isEmpty() ? View.GONE : View.VISIBLE);

    Set<String> ips = SunshineHost.getWifiIpAddresses(requireContext());
    ((TextView) view.findViewById(R.id.status_ip))
        .setText(
            ips.isEmpty()
                ? getString(R.string.status_no_network)
                : getString(R.string.status_ip, String.join(", ", ips)));

    // stop also recovers from an error because it restarts the app
    boolean canStop = running || error != null;
    view.findViewById(R.id.start_btn).setVisibility(canStop ? View.GONE : View.VISIBLE);
    view.findViewById(R.id.watch_btn).setVisibility(canStop ? View.GONE : View.VISIBLE);
    view.findViewById(R.id.stop_btn).setVisibility(canStop ? View.VISIBLE : View.GONE);
    _updateProfileText(view, Pref.getProfile());

    boolean hasMicrophone =
        requireContext().checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED;
    view.findViewById(R.id.microphone_card).setVisibility(hasMicrophone ? View.GONE : View.VISIBLE);
  }

  private void _updateProfile(View view) {
    Profile profile = Pref.getProfile();
    MaterialButtonToggleGroup group = view.findViewById(R.id.profile_group);
    if (profile == null) {
      group.clearChecked();
    } else {
      group.check(_buttonFor(profile));
    }
    _updateProfileText(view, profile);
  }

  private void _updateProfileText(View view, @Nullable Profile profile) {
    int host = R.string.profile_custom_desc;
    int tablet = 0;
    if (profile == Profile.MOVIES) {
      host = R.string.profile_movies_desc;
      tablet = R.string.profile_movies_tablet;
    } else if (profile == Profile.GAMES) {
      host = R.string.profile_games_desc;
      tablet = R.string.games_quality_desc;
    } else if (profile == Profile.SAVER) {
      host = R.string.profile_saver_desc;
      tablet = R.string.profile_saver_tablet;
    }
    ((TextView) view.findViewById(R.id.profile_desc)).setText(host);
    // the device that watches decides the quality, so it's not offered while sharing
    view.findViewById(R.id.tablet_card)
        .setVisibility(tablet == 0 || SunshineHost.isRunning() ? View.GONE : View.VISIBLE);
    view.findViewById(R.id.games_quality)
        .setVisibility(profile == Profile.GAMES ? View.VISIBLE : View.GONE);
    if (tablet != 0) {
      ((TextView) view.findViewById(R.id.tablet_settings)).setText(tablet);
    }
  }

  private static int _buttonFor(Profile profile) {
    switch (profile) {
      case MOVIES:
        return R.id.profile_movies_btn;
      case SAVER:
        return R.id.profile_saver_btn;
      default:
        return R.id.profile_games_btn;
    }
  }

  private static Profile _profileFor(int buttonId) {
    for (Profile profile : Profile.values()) {
      if (_buttonFor(profile) == buttonId) {
        return profile;
      }
    }
    return Profile.DEFAULT;
  }
}
