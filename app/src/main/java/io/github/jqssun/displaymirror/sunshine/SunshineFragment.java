package io.github.jqssun.displaymirror.sunshine;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import io.github.jqssun.displaymirror.MainActivity;
import io.github.jqssun.displaymirror.Pref;
import io.github.jqssun.displaymirror.R;
import io.github.jqssun.displaymirror.State;
import java.util.ArrayList;
import java.util.List;

public class SunshineFragment extends Fragment {
  private MaterialButton manageDisplayBtn;
  private SharedPreferences preferences;

  @Override
  public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setEnterTransition(
        new com.google.android.material.transition.MaterialSharedAxis(
            com.google.android.material.transition.MaterialSharedAxis.X, true));
    setReturnTransition(
        new com.google.android.material.transition.MaterialSharedAxis(
            com.google.android.material.transition.MaterialSharedAxis.X, false));
  }

  @Override
  public View onCreateView(
      LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
    View view = inflater.inflate(R.layout.fragment_sunshine, container, false);
    preferences = requireContext().getSharedPreferences(Pref.PREF_NAME, Context.MODE_PRIVATE);

    manageDisplayBtn = view.findViewById(R.id.manage_display_btn);

    manageDisplayBtn.setOnClickListener(
        v ->
            ((MainActivity) requireActivity())
                .manageDisplayInExtend(
                    SunshineState.getVirtualDisplayId(), MainActivity.SCREEN_SUNSHINE));

    // sunshine settings
    _initSunshineSettings(view);

    State.uiState.observe(
        getViewLifecycleOwner(),
        state ->
            manageDisplayBtn.setVisibility(
                SunshineState.getVirtualDisplayId() > 0 ? View.VISIBLE : View.GONE));
    return view;
  }

  @Override
  public void onResume() {
    super.onResume();
    ((MainActivity) requireActivity()).refresh();
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    SunshineServer.suppressPin = null;
  }

  private void _initSunshineSettings(View view) {
    EditText deviceNameEditText = view.findViewById(R.id.device_name_edit_text);
    deviceNameEditText.setText(Pref.getSunshineDeviceName());
    deviceNameEditText.setOnFocusChangeListener(
        (v, hasFocus) -> {
          if (!hasFocus) {
            String name = deviceNameEditText.getText().toString().trim();
            if (name.isEmpty()) {
              name = Pref.getDefaultSunshineDeviceName();
              deviceNameEditText.setText(name);
            }
            String stored = name.equals(Pref.getDefaultSunshineDeviceName()) ? "" : name;
            preferences.edit().putString(Pref.KEY_SUNSHINE_DEVICE_NAME, stored).apply();
          }
        });

    MaterialSwitch inputToExternalDisplayCheckbox =
        view.findViewById(R.id.input_to_external_display_checkbox);
    inputToExternalDisplayCheckbox.setSaveEnabled(false);
    inputToExternalDisplayCheckbox.setChecked(Pref.getSunshineInputToExternalDisplay());
    inputToExternalDisplayCheckbox.setOnCheckedChangeListener(
        (b, c) ->
            preferences.edit().putBoolean(Pref.KEY_SUNSHINE_INPUT_TO_EXTERNAL_DISPLAY, c).apply());

    MaterialSwitch showCursorCheckbox = view.findViewById(R.id.show_sunshine_cursor_checkbox);
    MaterialSwitch autoConnectCheckbox = view.findViewById(R.id.auto_connect_client_checkbox);
    LinearLayout clientConnectionContainer = view.findViewById(R.id.client_connection_container);
    Spinner clientSpinner = view.findViewById(R.id.client_spinner);
    MaterialButton connectClientButton = view.findViewById(R.id.connect_client_button);

    showCursorCheckbox.setSaveEnabled(false);
    showCursorCheckbox.setChecked(Pref.getSunshineShowCursor());
    showCursorCheckbox.setOnCheckedChangeListener(
        (b, c) -> {
          preferences.edit().putBoolean(Pref.KEY_SUNSHINE_SHOW_CURSOR, c).apply();
          SunshineMouse.setShowCursor(c);
        });

    MaterialSwitch h265Checkbox = view.findViewById(R.id.sunshine_h265_checkbox);
    // a restored view state could undo a profile change
    h265Checkbox.setSaveEnabled(false);
    h265Checkbox.setChecked(Pref.getSunshineH265());
    h265Checkbox.setOnCheckedChangeListener(
        (b, c) -> {
          preferences.edit().putBoolean(Pref.KEY_SUNSHINE_H265, c).apply();
          SunshineHost.updateHevcMode();
        });

    boolean autoConnect = Pref.getSunshineAutoConnectClient();
    autoConnectCheckbox.setSaveEnabled(false);
    autoConnectCheckbox.setChecked(autoConnect);
    clientConnectionContainer.setVisibility(autoConnect ? View.VISIBLE : View.GONE);
    autoConnectCheckbox.setOnCheckedChangeListener(
        (b, isChecked) -> {
          preferences.edit().putBoolean(Pref.KEY_SUNSHINE_AUTO_CONNECT_CLIENT, isChecked).apply();
          clientConnectionContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
          if (isChecked) _loadClientList(clientSpinner);
        });
    if (autoConnect) _loadClientList(clientSpinner);

    connectClientButton.setOnClickListener(
        v -> {
          String selectedClient = (String) clientSpinner.getSelectedItem();
          if (selectedClient != null && !selectedClient.isEmpty()) {
            if (selectedClient.equals(getString(R.string.manual_input))) {
              ManualClientInputDialog.show(requireContext());
            } else {
              preferences
                  .edit()
                  .putString(Pref.KEY_SUNSHINE_SELECTED_CLIENT, selectedClient)
                  .apply();
              int pin = (int) (Math.random() * 9000) + 1000;
              SunshineServer.suppressPin = String.valueOf(pin);
              ConnectToClient.connect(pin);
            }
          }
        });
  }

  private void _loadClientList(Spinner spinner) {
    String selectedClient = Pref.getSunshineSelectedClient();
    List<String> clients = new ArrayList<>();
    clients.add(getString(R.string.manual_input));
    if (!selectedClient.isEmpty()) clients.add(selectedClient);
    clients.addAll(SunshineState.discoveredClients);

    ArrayAdapter<String> adapter =
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, clients);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinner.setAdapter(adapter);

    if (!selectedClient.isEmpty()) {
      for (int i = 0; i < clients.size(); i++) {
        if (clients.get(i).equals(selectedClient)) {
          spinner.setSelection(i);
          break;
        }
      }
    }
  }
}
