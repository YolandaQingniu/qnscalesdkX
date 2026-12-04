package com.qingniu.qnble.demo.view;

import static com.qingniu.qnble.demo.view.FileUtile.fileToByteArray;
import static com.qingniu.qnble.demo.view.FileUtile.getUfwFile;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.qingniu.qnble.demo.R;
import com.qingniu.qnble.demo.adapter.ListAdapter;
import com.qingniu.qnble.demo.adapter.WifiAdapter;
import com.qingniu.qnble.demo.bean.WifiInfoModel;
import com.qingniu.qnble.demo.dialog.InputDialog;
import com.qingniu.qnble.demo.picker.MultiSelectGridDialog;
import com.qingniu.qnble.demo.picker.UserOperationDialog;
import com.qingniu.qnble.demo.util.DateUtils;
import com.qingniu.qnble.demo.util.QNDataUtils;
import com.qingniu.qnble.demo.util.QNDemoLogger;
import com.qingniu.qnble.demo.util.ExpandableSectionHelper;
import com.qingniu.qnble.demo.util.SlimUtils;
import com.qingniu.qnble.demo.util.ToastMaker;
import com.qingniu.qnble.demo.util.UserConst;
import com.qingniu.qnble.demo.util.Utils;
import com.qingniu.scale.constant.DecoderConst;
import com.qingniu.scale.measure.ble.va.ScaleVAManagerService;
import com.qingniu.scale.model.BleScale;
import com.qn.device.bean.HmacData;
import com.qn.device.constant.CheckStatus;
import com.qn.device.constant.QNIndicator;
import com.qn.device.constant.QNInfoConst;
import com.qn.device.constant.QNScaleEvent;
import com.qn.device.constant.QNScaleStatus;
import com.qn.device.listener.QNBleConnectionChangeListener;
import com.qn.device.listener.QNBleOTAListener;
import com.qn.device.listener.QNResultCallback;
import com.qn.device.listener.QNUserScaleDataListener;
import com.qn.device.out.QNBleApi;
import com.qn.device.out.QNWiFiConfig;
import com.qn.device.out.QNBleDevice;
import com.qn.device.out.QNBleOTAConfig;
import com.qn.device.out.QNScaleData;
import com.qn.device.out.QNScaleItemData;
import com.qn.device.out.QNScaleStoreData;
import com.qn.device.out.QNSlimDeviceConfig;
import com.qn.device.out.QNSlimUserCurveData;
import com.qn.device.out.QNSlimUserSlimConfig;
import com.qn.device.out.QNUser;
import com.qn.device.out.QNUserScaleConfig;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;

/**
 * wsp 双模秤连接界面
 */

public class UserScaleActivity extends AppCompatActivity implements View.OnClickListener, QNBleOTAListener {

    private static final String TAG = "UserScaleActivity";

    @BindView(R.id.snTextView)
    TextView snTextView;

    @BindView(R.id.bleVerTv)
    TextView bleVerView;

    @BindView(R.id.otaStatusTv)
    TextView otaStatusView;

    @BindView(R.id.batteryTv)
    TextView batteryTv;
    private int bleStatus;


    @BindView(R.id.slim_ll)
    LinearLayout slimLl;
    @BindView(R.id.update_slim_device_btn)
    Button updateSlimDeviceBtn;
    @BindView(R.id.update_slim_user_btn)
    Button updateSlimUserBtn;
    @BindView(R.id.reset_slim_btn)
    Button resetSlimBtn;

    @BindView(R.id.chasingZeroBtn)
    Button chasingZeroBtn;
    @BindView(R.id.kalmanBtn)
    Button kalmanBtn;

    @BindView(R.id.storageBtn)
    Button storageBtn;

    @BindView(R.id.measureHmacBtn)
    Button measureHmacBtn;

    @BindView(R.id.userHmacInput)
    EditText userHmacInput;

    @BindView(R.id.userHmacStateTv)
    TextView userHmacStateTv;

    @BindView(R.id.measureNumInput)
    EditText measureNumInput;

    @BindView(R.id.measureNumStateTv)
    TextView measureNumStateTv;


    public static Intent getCallIntent(Context context, QNBleDevice device, QNUserScaleConfig qnUserScaleConfig) {
        return new Intent(context, UserScaleActivity.class)
                .putExtra(UserConst.DEVICE, device)
                .putExtra(UserConst.WSPCONFIG, qnUserScaleConfig);
    }

    @BindView(R.id.connectBtn)
    Button mConnectBtn;
    @BindView(R.id.otaBtn)
    Button otaBtn;
    @BindView(R.id.resetBtn)
    Button resetBtn;

    @BindView(R.id.ota9Btn)
    Button ota9Btn;

    @BindView(R.id.ota10Btn)
    Button ota10Btn;

    @BindView(R.id.registerUserIndex)
    TextView registerUserIndex;
    @BindView(R.id.statusTv)
    TextView mStatusTv;
    @BindView(R.id.weightTv)
    TextView mWeightTv;
    @BindView(R.id.back_tv)
    TextView mBackTv;
    @BindView(R.id.listView)
    ListView mListView;
    @BindView(R.id.stroteDataTest)
    Button stroteDataTest;

    @BindView(R.id.reCalcBtn)
    Button reCalcBtn;

    private String measureHmac;

    private boolean refreshingMeasureNum;

    private QNBleDevice mBleDevice;
    private final List<QNScaleItemData> mDatas = new ArrayList<>();
    private QNBleApi mQNBleApi;

    private QNUserScaleConfig mQnUserScaleConfig;

    private boolean mIsConnected;

    private ListAdapter listAdapter;

    @BindView(R.id.wsp_wifi_japan_area)
    CheckBox wifiJapanArea;
    @BindView(R.id.scan_wsp_wifi_btn)
    Button scanWifiBtn;
    @BindView(R.id.wsp_wifi_panel)
    LinearLayout wifiPanel;
    @BindView(R.id.wsp_wifi_status)
    TextView wifiStatus;
    @BindView(R.id.wsp_wifi_list)
    RecyclerView wifiList;

    private final List<WifiInfoModel> wifiResults = new ArrayList<>();
    private WifiAdapter wifiAdapter;
    private boolean isScanningWifi;

    private final QNBleOTAListener qnBleOTAListener = new QNBleOTAListener() {
        @Override
        public void onOTAStart(QNBleDevice device) {
            QNDemoLogger.d("UserScaleActivity", "onOtaStart");
            otaStatusView.setText("onOtaStart");
        }

        @Override
        public void onOTAUpgrading(QNBleDevice device) {
            QNDemoLogger.d("UserScaleActivity", "onOTAUpgrading");
            otaStatusView.setText("onOTAUpgrading");
        }

        @Override
        public void onOTACompleted(QNBleDevice device) {
            QNDemoLogger.d("UserScaleActivity", "onOTACompleted");
            otaStatusView.setText("onOTACompleted");
        }

        @Override
        public void onOTAFailed(QNBleDevice device, int errorCode) {
            QNDemoLogger.d("UserScaleActivity", "onOTAFailed " + errorCode);
            otaStatusView.setText("onOTAFailed " + errorCode);
        }

        @Override
        public void onOTAProgress(QNBleDevice device, int progress, int otaStep) {
            QNDemoLogger.d("UserScaleActivity", "onOTAProgress " + otaStep + "  " + progress);
            otaStatusView.setText("onOTAProgress 阶段 " + otaStep + " 进度 " + progress);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wsp_scale);
        mQNBleApi = QNBleApi.getInstance(this);
        ButterKnife.bind(this);
        ExpandableSectionHelper.bind(this, R.id.wsp_wifi_toggle, R.id.wsp_wifi_content,
                R.string.wsp_wifi_collapsed, R.string.wsp_wifi_expanded);
        ExpandableSectionHelper.bind(this, R.id.scale_versions_toggle, R.id.scale_versions_content,
                R.string.scale_versions_collapsed, R.string.scale_versions_expanded);
        initIntent();
        initView();
        initData();
        QNBleApi.getInstance(this).setQNBleOTAListener(qnBleOTAListener);
    }

    private void initData() {
        initBleConnectStatus();
        initUserData(); //设置数据监听器,返回数据,需在连接当前设备前设置
    }

    private void initBleConnectStatus() {
        mQNBleApi.setBleConnectionChangeListener(new QNBleConnectionChangeListener() {
            //正在连接
            @Override
            public void onConnecting(QNBleDevice device) {
                setBleStatus(QNScaleStatus.STATE_CONNECTING);
            }

            //已连接
            @Override
            public void onConnected(QNBleDevice device) {
                setBleStatus(QNScaleStatus.STATE_CONNECTED);
                refreshMeasureNumUi();
            }

            @Override
            public void onServiceSearchComplete(QNBleDevice device) {

            }

            //正在断开连接，调用断开连接时，会马上回调
            @Override
            public void onDisconnecting(QNBleDevice device) {
                setBleStatus(QNScaleStatus.STATE_DISCONNECTING);
            }

            // 断开连接，断开连接后回调
            @Override
            public void onDisconnected(QNBleDevice device) {
                setBleStatus(QNScaleStatus.STATE_DISCONNECTED);
            }

            //出现了连接错误，错误码参考附表
            @Override
            public void onConnectError(QNBleDevice device, int errorCode) {
                QNDemoLogger.d("UserScaleActivity", "onConnectError:" + errorCode);
                setBleStatus(QNScaleStatus.STATE_DISCONNECTED);
            }


            @Override
            public void onStartInteracting(QNBleDevice device) {
                QNDemoLogger.d("UserScaleActivity", "onStartInteracting");
            }
        });
    }

    private void connectQnWspDevice(QNBleDevice device) {
        storageBtn.setVisibility(View.GONE);
        mQNBleApi.connectUserScaleDevice(device, mQnUserScaleConfig, new QNResultCallback() {
            @Override
            public void onResult(int code, String msg) {
                QNDemoLogger.e("UserScaleActivity", "用户模式连接 wifi 配置code:" + code + ",msg:" + msg);
            }
        });
    }


    private void initUserData() {
        mQNBleApi.setDataListener(new QNUserScaleDataListener() {

            @Override
            public void onGetBarCode(String devMac, String barCode) {

            }

            @Override
            public void onGetBarCodeFail(String devMac) {

            }

            @Override
            public void onGetBarCodeGunState(String devMac, boolean isConnected) {

            }

            @Override
            public void registerUserComplete(QNBleDevice device, QNUser user) {
                QNDemoLogger.d("UserScaleActivity", "注册返回的用户索引：" + user.getIndex());
                registerUserIndex.setText(getResources().getString(R.string.register_user_index) + user.getIndex());
            }

            @Override
            public void onGetUnsteadyWeight(QNBleDevice device, double weight) {
                QNDemoLogger.d("UserScaleActivity", "体重是:" + weight);
                mWeightTv.setText(initWeight(weight));
            }

            @Override
            public void onGetScaleData(QNBleDevice device, QNScaleData data) {
                QNDemoLogger.d("UserScaleActivity", "收到测量数据");
                boolean isEightData = data.getItemValue(QNIndicator.TYPE_LEFT_ARM_MUSCLE_WEIGHT_INDEX) > 0;
                listAdapter.setEight(isEightData);

                onReceiveScaleData(data);
                QNScaleItemData fatValue = data.getItem(QNIndicator.TYPE_SUBFAT);
                if (fatValue != null) {
                    String value = String.valueOf(fatValue.getValue());
                    QNDemoLogger.d("UserScaleActivity", "收到皮下脂肪数据:" + value);
                }
                QNDemoLogger.d("UserScaleActivity", "加密hmac为:" + data.getHmac());
//                QNDemoLogger.d("UserScaleActivity", "收到体脂肪:"+data.getItem(QNIndicator.TYPE_BODYFAT).getValue());

                if (data.getItemValue(QNIndicator.TYPE_LEFT_ARM_MUSCLE_WEIGHT_INDEX) > 0) {

                    QNUser qnUser = data.getQnUser();


                    int gender = 0;
                    if (QNInfoConst.GENDER_MAN.equals(qnUser.getGender())) {
                        gender = 1;
                    }

                    JSONObject object = new JSONObject();

                    try {
                        object.putOpt("gender", gender);
                        object.putOpt("birthday", DateUtils.dateToString(qnUser.getBirthDay()));
                        object.putOpt("height", qnUser.getHeight());
                        object.putOpt("bmi", data.getItemValue(QNIndicator.TYPE_BMI));
                        object.putOpt("bmr", data.getItemValue(QNIndicator.TYPE_BMR));
                        object.putOpt("body_age", data.getItemValue(QNIndicator.TYPE_BODY_AGE));
                        object.putOpt("bodyfat", data.getItemValue(QNIndicator.TYPE_BODYFAT));
                        object.putOpt("bodyfat_left_arm", data.getItemValue(QNIndicator.TYPE_LEFT_ARM_FAT_INDEX));
                        object.putOpt("bodyfat_left_leg", data.getItemValue(QNIndicator.TYPE_LEFT_LEG_FAT_INDEX));
                        object.putOpt("bodyfat_right_arm", data.getItemValue(QNIndicator.TYPE_RIGHT_ARM_FAT_INDEX));
                        object.putOpt("bodyfat_right_leg", data.getItemValue(QNIndicator.TYPE_RIGHT_LEG_FAT_INDEX));
                        object.putOpt("bodyfat_trunk", data.getItemValue(QNIndicator.TYPE_TRUNK_FAT_INDEX));
                        object.putOpt("bone", data.getItemValue(QNIndicator.TYPE_BONE));
                        object.putOpt("lbm", data.getItemValue(QNIndicator.TYPE_LBM));
                        object.putOpt("muscle", data.getItemValue(QNIndicator.TYPE_MUSCLE));
                        object.putOpt("protein", data.getItemValue(QNIndicator.TYPE_PROTEIN));
                        object.putOpt("subfat", data.getItemValue(QNIndicator.TYPE_SUBFAT));
                        object.putOpt("visfat", data.getItemValue(QNIndicator.TYPE_VISFAT));
                        object.putOpt("water", data.getItemValue(QNIndicator.TYPE_WATER));
                        object.putOpt("weight", data.getItemValue(QNIndicator.TYPE_WEIGHT));
                        object.putOpt("sinew", data.getItemValue(QNIndicator.TYPE_MUSCLE_MASS));
                        object.putOpt("sinew_left_arm", data.getItemValue(QNIndicator.TYPE_LEFT_ARM_MUSCLE_WEIGHT_INDEX));
                        object.putOpt("sinew_left_leg", data.getItemValue(QNIndicator.TYPE_LEFT_LEG_MUSCLE_WEIGHT_INDEX));
                        object.putOpt("sinew_right_arm", data.getItemValue(QNIndicator.TYPE_RIGHT_ARM_MUSCLE_WEIGHT_INDEX));
                        object.putOpt("sinew_right_leg", data.getItemValue(QNIndicator.TYPE_RIGHT_LEG_MUSCLE_WEIGHT_INDEX));
                        object.putOpt("sinew_trunk", data.getItemValue(QNIndicator.TYPE_TRUNK_MUSCLE_WEIGHT_INDEX));
                        object.putOpt("score", data.getItemValue(QNIndicator.TYPE_SCORE));

                    } catch (JSONException e) {
                        e.printStackTrace();
                    }


                    startActivity(WebEightElectroActivity.getCallIntent(UserScaleActivity.this, object));
                }
            }

            @Override
            public void onGetStoredScale(QNBleDevice device, List<QNScaleStoreData> storedDataList) {
                QNDemoLogger.d("UserScaleActivity", "收到存储数据 " + storedDataList.size() + "条");

                QNSlimUserCurveData curveData = SlimUtils.qnSlimUserCurveData;
                if (curveData != null) {
                    QNUser curUser = mQnUserScaleConfig.getCurUser();
                    mQNBleApi.updateUserCurveData(curUser.getIndex(), curveData, new QNResultCallback() {
                        @Override
                        public void onResult(int code, String msg) {
                            QNDemoLogger.d("UserScaleActivity", "updateUserCurveData: " + msg);
                        }
                    });
                }

                if (storedDataList != null && storedDataList.size() > 0) {
                    storageBtn.setVisibility(View.VISIBLE);
                    ArrayList<QNScaleStoreData> arrayList = new ArrayList<>();
                    arrayList.addAll(storedDataList);
                    QNDataUtils.qnScaleStoreDataList = arrayList;
                } else {
                    storageBtn.setVisibility(View.GONE);
                    QNDataUtils.qnScaleStoreDataList = null;
                }

//                QNScaleStoreData data = storedDataList.get(0);
                for (int i = 0; i < storedDataList.size(); i++) {
                    QNDemoLogger.d("UserScaleActivity", "收到存储数据: 体重: " + storedDataList.get(i).getWeight() + "  hmac: " + storedDataList.get(i).getHmac());
                }
//                data.setUser(mQnUserScaleConfig.getCurUser());
//                QNScaleData qnScaleData = data.generateScaleData();
//                onReceiveScaleData(qnScaleData);
            }

            @Override
            public void onGetElectric(QNBleDevice device, int electric) {
                String text = "收到电池电量百分比:" + electric;
                QNDemoLogger.d("UserScaleActivity", text);
                if (electric == DecoderConst.NONE_BATTERY_VALUE) {//获取电池信息失败
                    return;
                }
                Toast.makeText(UserScaleActivity.this, text, Toast.LENGTH_SHORT).show();
            }

            //测量过程中的连接状态
            @Override
            public void onScaleStateChange(QNBleDevice device, int status) {
                QNDemoLogger.d("UserScaleActivity", "秤的连接状态是:" + status);
                if (status == QNScaleStatus.EVENT_SCALE_NOW_NEED_OTA) {
                    otaStatusView.setText("秤需要下发升级数据!");
                    Toast.makeText(UserScaleActivity.this, "秤需要下发升级数据!", Toast.LENGTH_SHORT).show();
                }
                setBleStatus(status);
            }

            @Override
            public void onScaleEventChange(QNBleDevice device, int scaleEvent) {
                QNDemoLogger.d("UserScaleActivity", "秤的事件是:" + scaleEvent);
                if (!isCurrentWifiDevice(device)) {
                    return;
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (scaleEvent == QNScaleEvent.EVENT_WIFI_SCAN_START) {
                        beginWifiScan();
                    } else if (scaleEvent == QNScaleEvent.EVENT_WIFI_SCAN_FINISH && isScanningWifi) {
                        isScanningWifi = false;
                        scanWifiBtn.setEnabled(true);
                        wifiStatus.setText(wifiResults.isEmpty()
                                ? getString(R.string.wsp_wifi_scan_empty)
                                : getString(R.string.wsp_wifi_scan_finished, wifiResults.size()));
                    }
                });
            }

            @Override
            public void onScanDeviceWifi(QNBleDevice device, String ssid, int rssi) {
                if (!isCurrentWifiDevice(device)) {
                    return;
                }
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && isScanningWifi) {
                        addWifiResult(ssid, rssi);
                    }
                });
            }

            @Override
            public void readSnComplete(QNBleDevice qnBleDevice, String s) {

            }

            @Override
            public void onGetBleVer(QNBleDevice device, int bleVer, int firmwareVer) {
                QNDemoLogger.d("UserScaleActivity", "onGetBleVer: mac=" + (device == null ? "null" : device.getMac())
                        + ", bleVer=" + bleVer + ", firmwareVer=" + firmwareVer);
                runOnUiThread(() -> {
                    bleVerView.setText(getString(R.string.scale_versions, bleVer, firmwareVer));
                });
            }

            @Override
            public void onGetBatteryLevel(QNBleDevice device, int batteryLevel, boolean isLowLevel) {
                batteryTv.setText("当前电量 " + batteryLevel + " 是否低电 " + isLowLevel);
            }
        });
    }

    private void initIntent() {
        Intent intent = getIntent();
        if (intent != null) {
            mBleDevice = intent.getParcelableExtra(UserConst.DEVICE);
            mQnUserScaleConfig = intent.getParcelableExtra(UserConst.WSPCONFIG);

            QNDataUtils.mQnUserScaleConfig = mQnUserScaleConfig;
            QNDataUtils.mBleDevice = mBleDevice;

            if (mBleDevice != null && mBleDevice.isSlimScale()) {
                slimLl.setVisibility(View.VISIBLE);
            } else {
                slimLl.setVisibility(View.GONE);
            }
        }
    }

    private String initWeight(double weight) {
        int unit = mQNBleApi.getConfig().getUnit();
        return mQNBleApi.convertWeightWithTargetUnit(weight, unit);
    }

    @OnClick(R.id.chasingZeroBtn)
    public void onChasingZeroBtnClicked() {
        ScaleVAManagerService.getInstance(this).sendZeroCommand();
    }

    /**
     * kalman拟合反写
     */
    @OnClick(R.id.kalmanBtn)
    public void onKalmanBtnClicked() {
        showSimpleInputDialog();
    }

    private String lastInputHmac;

    // 示例 1：基础用法
    private void showSimpleInputDialog() {

        lastInputHmac = null;

        InputDialog dialog = new InputDialog(this);
        dialog.setOnInputListener(new InputDialog.OnInputListener() {
            @Override
            public void onConfirm(String inputText) {
                // 处理输入内容
                if (!TextUtils.isEmpty(inputText)) {

                    try {
                        HmacData hmacData = mQNBleApi.data(inputText);
                        if (hmacData == null) {
                            Toast.makeText(UserScaleActivity.this,
                                    "输入内容不合法", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        Toast.makeText(UserScaleActivity.this,
                                "已设置" + inputText, Toast.LENGTH_SHORT).show();

                        // 这里可以处理输入的内容
                        // 例如：更新UI、保存到数据库、发送网络请求等
                        handleInputText(inputText);

                    } catch (Exception e) {
                        QNDemoLogger.d("InputDialog", "用户输入出错: " + e);
                    }

                } else {
                    Toast.makeText(UserScaleActivity.this,
                            "输入内容为空", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancel() {
                Toast.makeText(UserScaleActivity.this, "已取消", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void handleInputText(String text) {
        // 处理输入文本的逻辑
        Log.d("InputDialog", "用户输入: " + text);
        lastInputHmac = text;
    }


    @OnClick(R.id.update_weight_btn)
    public void onUpdateWeightBtnClicked() {
        double weight = 60.0;
        mQNBleApi.updateUserScaleIdentifyWeight(weight, new QNResultCallback() {
            @Override
            public void onResult(int code, String msg) {
                Toast.makeText(UserScaleActivity.this, "更新体重为: " + weight + " " + msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @OnClick(R.id.delete_user_btn)
    public void onDeleteUserBtnClicked() {
        new MultiSelectGridDialog(this, new MultiSelectGridDialog.OnMultiSelectListener() {
            @Override
            public void onSelected(List<Integer> selectedItems) {
                // 处理选中结果
                Toast.makeText(UserScaleActivity.this, "选中的索引: " + selectedItems, Toast.LENGTH_SHORT).show();
                mQNBleApi.deleteScaleUsers(selectedItems, new QNResultCallback() {
                    @Override
                    public void onResult(int code, String msg) {
                        Toast.makeText(UserScaleActivity.this, "删除用户: " + msg, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).show();
    }

    @OnClick(R.id.switch_user_btn)
    public void onSwitchUserBtnClicked() {

        QNUser curUser = mQnUserScaleConfig.getCurUser();

        // 显示对话框
        new UserOperationDialog(this, new UserOperationDialog.OnOperationSelectedListener() {
            @Override
            public void onOperationSelected(boolean isRegister, Integer index, int secret) {

                QNUser user = null;

                if (isRegister) {
                    // 执行注册操作
                    Toast.makeText(UserScaleActivity.this, "执行新注册用户", Toast.LENGTH_SHORT).show();
                    // 这里添加注册逻辑
                    user = mQNBleApi.buildUser(curUser.getUserId(), curUser.getHeight(), curUser.getGender(), curUser.getBirthDay(),
                            curUser.getAthleteType(), curUser.getUserShape(), curUser.getUserGoal(), curUser.getClothesWeight(), 0, 0,
                            new QNResultCallback() {
                                @Override
                                public void onResult(int code, String msg) {

                                }
                            });
                } else {
                    // 执行切换操作，index 为 1-8
                    Toast.makeText(UserScaleActivity.this, "执行覆盖用户，index: " + index, Toast.LENGTH_SHORT).show();
                    // 这里添加切换逻辑
                    user = mQNBleApi.buildUser(curUser.getUserId(), curUser.getHeight(), curUser.getGender(), curUser.getBirthDay(),
                            curUser.getAthleteType(), curUser.getUserShape(), curUser.getUserGoal(), curUser.getClothesWeight(), index, secret,
                            new QNResultCallback() {
                                @Override
                                public void onResult(int code, String msg) {

                                }
                            });
                }

                mQNBleApi.switchUserScaleUser(user, new QNResultCallback() {
                    @Override
                    public void onResult(int code, String msg) {
                        Toast.makeText(UserScaleActivity.this, "执行switchUserScaleUser", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).show();

    }

    @OnClick(R.id.update_slim_device_btn)
    public void onUpdateSlimDeviceBtnClicked() {
        QNSlimDeviceConfig qnSlimDeviceConfig = SlimUtils.qnSlimDeviceConfig;
        if (qnSlimDeviceConfig != null) {

            //把提醒时间设置为两分钟后
            String[] time = getTwoMinutesLaterTime();
            qnSlimDeviceConfig.setAlarmHour(Integer.parseInt(time[0]));
            qnSlimDeviceConfig.setAlarmMinute(Integer.parseInt(time[1]));

            mQNBleApi.updateSlimDeviceConfig(qnSlimDeviceConfig, new QNResultCallback() {
                @Override
                public void onResult(int code, String msg) {
                    if (code == CheckStatus.OK.getCode()) {
                        Toast.makeText(UserScaleActivity.this, "设置方法调用成功, 请等待两分钟后查看闹钟提醒", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(UserScaleActivity.this, "设置方法调用失败", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } else {
            Toast.makeText(UserScaleActivity.this, "请先设置参数", Toast.LENGTH_SHORT).show();
        }
    }

    public static String[] getTwoMinutesLaterTime() {
        // 1. 获取当前时间
        Calendar calendar = Calendar.getInstance();
        Date currentTime = calendar.getTime();

        // 2. 将时间增加两分钟
        calendar.add(Calendar.MINUTE, 2);
        Date twoMinutesLater = calendar.getTime();

        // 3. 格式化以获取小时和分钟
        SimpleDateFormat hourFormat = new SimpleDateFormat("HH", Locale.getDefault());
        SimpleDateFormat minuteFormat = new SimpleDateFormat("mm", Locale.getDefault());

        String hour = hourFormat.format(twoMinutesLater);
        String minute = minuteFormat.format(twoMinutesLater);

        return new String[]{hour, minute};
    }

    @OnClick({R.id.update_slim_user_btn})
    public void onUpdateSlimUserBtnClicked() {
        QNSlimUserSlimConfig qnSlimUserSlimConfig = SlimUtils.qnSlimUserSlimConfig;
        if (qnSlimUserSlimConfig != null) {
            QNUser curUser = mQnUserScaleConfig.getCurUser();
            mQNBleApi.updateUserSlimConfig(curUser.getIndex(), qnSlimUserSlimConfig, new QNResultCallback() {
                @Override
                public void onResult(int code, String msg) {
                    Toast.makeText(UserScaleActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            Toast.makeText(UserScaleActivity.this, "请先设置参数", Toast.LENGTH_SHORT).show();
        }
    }

    @OnClick(R.id.reset_slim_btn)
    public void onResetSlimBtnClicked() {
        mQNBleApi.restoreFactorySettings(new QNResultCallback() {
            @Override
            public void onResult(int code, String msg) {
                Toast.makeText(UserScaleActivity.this, "恢复出厂设置成功", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void initView() {
        if (mQnUserScaleConfig.getWifiConfig() != null) {
            wifiJapanArea.setChecked(mQnUserScaleConfig.getWifiConfig().isJapanArea());
        }
        wifiJapanArea.setOnCheckedChangeListener((button, checked) -> {
            if (mQnUserScaleConfig.getWifiConfig() != null) {
                mQnUserScaleConfig.getWifiConfig().setJapanArea(checked);
            }
        });
        scanWifiBtn.setOnClickListener(v -> scanWifi());
        wifiAdapter = new WifiAdapter(wifiResults);
        wifiList.setLayoutManager(new LinearLayoutManager(this));
        wifiList.setAdapter(wifiAdapter);
        mConnectBtn.setOnClickListener(this);
        resetBtn.setOnClickListener(this);
        otaBtn.setOnClickListener(this);
        ota9Btn.setOnClickListener(this);
        ota10Btn.setOnClickListener(this);
        mBackTv.setOnClickListener(this);
        QNUser curUser = mQnUserScaleConfig.getCurUser();
        userHmacInput.setText(curUser.getHmac());
        userHmacInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                curUser.setHmac(s.toString());
                updateUserHmacState(curUser);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        updateUserHmacState(curUser);
        refreshMeasureNumUi();
        measureNumInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (refreshingMeasureNum) {
                    return;
                }
                updateCurrentUserMeasureNum(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        listAdapter = new ListAdapter(mDatas, mQNBleApi, mQnUserScaleConfig.getCurUser(), mBleDevice);
        mListView.setAdapter(listAdapter);
        listAdapter.notifyDataSetChanged();
    }

    private boolean isCurrentWifiDevice(QNBleDevice device) {
        return device != null && mBleDevice != null
                && TextUtils.equals(device.getMac(), mBleDevice.getMac());
    }

    private void scanWifi() {
        if (mBleDevice == null || (!mBleDevice.isOldWspScale() && !mBleDevice.isNewWspScale())
                || !mBleDevice.isSupportScanWifi()) {
            Toast.makeText(this, R.string.wsp_wifi_scan_unsupported, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!mIsConnected) {
            Toast.makeText(this, R.string.wsp_wifi_scan_connect_first, Toast.LENGTH_SHORT).show();
            return;
        }
        if (isScanningWifi) {
            return;
        }
        QNWiFiConfig scanConfig = new QNWiFiConfig();
        scanConfig.setJapanArea(wifiJapanArea.isChecked());
        mQNBleApi.scanScaleWifiSsid(scanConfig, (code, msg) -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (code == CheckStatus.OK.getCode()) {
                beginWifiScan();
            } else {
                String error = code == CheckStatus.ERROR_DEVICE_TYPE.getCode()
                        || code == CheckStatus.ERROR_DEVICE_NOSUPPORT_FUNCTION.getCode()
                        ? getString(R.string.wsp_wifi_scan_unsupported)
                        : getString(R.string.wsp_wifi_scan_error, code, msg);
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        }));
    }

    private void beginWifiScan() {
        if (isScanningWifi) {
            return;
        }
        isScanningWifi = true;
        scanWifiBtn.setEnabled(false);
        wifiResults.clear();
        wifiAdapter.notifyDataSetChanged();
        wifiPanel.setVisibility(View.VISIBLE);
        wifiStatus.setText(getString(R.string.wsp_wifi_scanning, 0));
    }

    private void addWifiResult(String ssid, int rssi) {
        // 同一 SSID 的后续上报更新信号强度，避免重复显示。
        for (int i = 0; i < wifiResults.size(); i++) {
            WifiInfoModel wifi = wifiResults.get(i);
            if (TextUtils.equals(wifi.ssid, ssid)) {
                wifi.level = rssi;
                wifiAdapter.notifyItemChanged(i);
                return;
            }
        }
        wifiResults.add(new WifiInfoModel(ssid, rssi));
        wifiAdapter.notifyItemInserted(wifiResults.size() - 1);
        wifiStatus.setText(getString(R.string.wsp_wifi_scanning, wifiResults.size()));
    }


    @Override
    protected void onResume() {
        super.onResume();
        refreshMeasureNumUi();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        doDisconnect();
        mQNBleApi.setBleConnectionChangeListener(null);
        mQNBleApi.setDataListener(null);
    }


    private void onReceiveScaleData(QNScaleData md) {

        measureHmac = md.getHmac();

        mDatas.clear();
        mDatas.addAll(md.getAllItem());
        listAdapter.notifyDataSetChanged();
    }

    private void updateUserHmacState(QNUser user) {
        if (user == null) {
            userHmacStateTv.setText("当前用户 Hmac：当前用户为空");
            return;
        }

        String hmac = user.getHmac();
        String inputHmac = userHmacInput == null ? "" : userHmacInput.getText().toString();
        boolean inputMatchesUser = hmac == null ? inputHmac.isEmpty() : hmac.equals(inputHmac);
        String state;
        if (hmac == null) {
            state = "null";
        } else if (hmac.isEmpty()) {
            state = "空串 (\"\")";
        } else {
            state = "非空";
        }

        StringBuilder text = new StringBuilder("当前用户 Hmac：").append(state);
        if (!inputMatchesUser) {
            text.append("；输入框待设置：");
            text.append(inputHmac.isEmpty() ? "空串 (\"\")" : "非空");
        }
        userHmacStateTv.setText(text.toString());
    }

    private void refreshMeasureNumUi() {
        if (measureNumInput == null || measureNumStateTv == null) {
            return;
        }

        QNUser curUser = mQnUserScaleConfig == null ? null : mQnUserScaleConfig.getCurUser();
        refreshingMeasureNum = true;
        if (curUser == null) {
            measureNumInput.setText("");
            measureNumStateTv.setText("当前用户 measureNum：当前用户为空");
        } else {
            String measureNum = String.valueOf(curUser.getMeasureNum());
            measureNumInput.setText(measureNum);
            measureNumInput.setSelection(measureNum.length());
            updateMeasureNumState(curUser);
        }
        refreshingMeasureNum = false;
    }

    private void updateCurrentUserMeasureNum(String input) {
        QNUser curUser = mQnUserScaleConfig == null ? null : mQnUserScaleConfig.getCurUser();
        if (curUser == null) {
            measureNumStateTv.setText("当前用户 measureNum：当前用户为空");
            return;
        }

        String value = input.trim();
        if (value.isEmpty()) {
            return;
        }

        try {
            long measureNum = Long.parseLong(value);
            if (measureNum < 0 || measureNum > Integer.MAX_VALUE) {
                return;
            }
            curUser.setMeasureNum((int) measureNum);
            updateMeasureNumState(curUser);
        } catch (NumberFormatException ignored) {
        }
    }

    private void updateMeasureNumState(QNUser user) {
        measureNumStateTv.setText("当前用户 measureNum：" + user.getMeasureNum());
    }

    private void setBleStatus(int bleStatus) {
        this.bleStatus = bleStatus;
        String stateString;
        String btnString;
        switch (bleStatus) {
            case QNScaleStatus.STATE_CONNECTING: {
                stateString = getResources().getString(R.string.connecting);
                btnString = getResources().getString(R.string.disconnected);
                mIsConnected = true;
                break;
            }
            case QNScaleStatus.STATE_CONNECTED: {
                stateString = getResources().getString(R.string.connected);
                btnString = getResources().getString(R.string.disconnected);
                mIsConnected = true;
                break;
            }
            case QNScaleStatus.STATE_DISCONNECTING: {
                stateString = getResources().getString(R.string.disconnect_in_progress);
                btnString = getResources().getString(R.string.connect);
                mIsConnected = false;

                break;
            }
            case QNScaleStatus.STATE_LINK_LOSS: {
                stateString = getResources().getString(R.string.connection_disconnected);
                btnString = getResources().getString(R.string.connect);
                mIsConnected = false;
                break;
            }
            case QNScaleStatus.STATE_START_MEASURE: {
                stateString = getResources().getString(R.string.measuring);
                btnString = getResources().getString(R.string.disconnected);
                break;
            }
            case QNScaleStatus.STATE_REAL_TIME: {
                stateString = getResources().getString(R.string.real_time_weight_measurement);
                btnString = getResources().getString(R.string.disconnected);
                break;
            }
            case QNScaleStatus.STATE_BODYFAT: {
                stateString = getResources().getString(R.string.impedance_measured);
                btnString = getResources().getString(R.string.disconnected);
                break;
            }
            case QNScaleStatus.STATE_HEART_RATE: {
                stateString = getResources().getString(R.string.measuring_heart_rate);
                btnString = getResources().getString(R.string.disconnected);
                break;
            }
            case QNScaleStatus.STATE_MEASURE_COMPLETED: {
                stateString = getResources().getString(R.string.measure_complete);
                btnString = getResources().getString(R.string.disconnected);
                break;
            }
            case QNScaleStatus.STATE_WIFI_BLE_START_NETWORK:
                stateString = getResources().getString(R.string.start_set_wifi);
                btnString = getResources().getString(R.string.disconnected);
                QNDemoLogger.d("UserScaleActivity", "开始设置WiFi");
                break;
            case QNScaleStatus.STATE_WIFI_BLE_NETWORK_FAIL:
                stateString = getResources().getString(R.string.failed_to_set_wifi);
                btnString = getResources().getString(R.string.disconnected);
                QNDemoLogger.d("UserScaleActivity", "设置WiFi失败");
                //配网成功或失败后都立刻断开连接
                doDisconnect();
                break;
            case QNScaleStatus.STATE_WIFI_BLE_NETWORK_SUCCESS:
                stateString = getResources().getString(R.string.success_to_set_wifi);
                btnString = getResources().getString(R.string.disconnected);
                QNDemoLogger.d("UserScaleActivity", "设置WiFi成功");
                //配网成功或失败后都立刻断开连接
                doDisconnect();
                break;
            case QNScaleStatus.EVENT_SCALE_NOW_NEED_OTA:
                stateString = mStatusTv.getText().toString();
                btnString = mConnectBtn.getText().toString();
                break;
            default: {
                stateString = getResources().getString(R.string.connection_disconnected);
                btnString = getResources().getString(R.string.connect);
                mIsConnected = false;
                break;
            }
        }
        mStatusTv.setText(stateString);
        mConnectBtn.setText(btnString);
        if (!mIsConnected && isScanningWifi) {
            isScanningWifi = false;
            scanWifiBtn.setEnabled(true);
            wifiStatus.setText(R.string.wsp_wifi_scan_interrupted);
            Toast.makeText(this, R.string.wsp_wifi_scan_interrupted, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.resetBtn:
                if (bleStatus != QNScaleStatus.STATE_DISCONNECTED) {
                    mQNBleApi.restoreFactorySettingsCallback(new QNResultCallback() {
                        @Override
                        public void onResult(int code, String msg) {

                        }
                    });
                } else {
                    QNDemoLogger.d("UserScaleActivity", "请连接秤");
                    ToastMaker.show(this, "请连接秤");
                }
                break;
            case R.id.otaBtn:

                File filesDir = getExternalFilesDir(null);
                if (filesDir != null) {
                    File[] files = filesDir.listFiles();
                    String[] strings = new String[files.length];

                    for (int i = 0; i < files.length; i++) {
                        strings[i] = files[i].getName();
                    }

                    new AlertDialog.Builder(this)
                            .setNegativeButton("取消", null)
                            .setItems(strings, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    File file = files[which];
                                    BleScale bleScale = new BleScale();
                                    bleScale.setMac(mBleDevice.getMac());
//                                        OTAServiceManager.getInstance(WspScaleActivity.this).startConnect(WspScaleActivity.this, bleScale, path);

                                    QNBleOTAConfig otaConfig = new QNBleOTAConfig();
                                    otaConfig.setOTAData(file2buf(file));
                                    otaConfig.setOTAVer(which + 1);

                                    mQnUserScaleConfig.setOtaConfig(otaConfig);
                                    mQNBleApi.setQNBleOTAListener(UserScaleActivity.this);
                                    storageBtn.setVisibility(View.GONE);
                                    mQNBleApi.connectUserScaleDevice(mBleDevice, mQnUserScaleConfig, new QNResultCallback() {
                                        @Override
                                        public void onResult(int code, String msg) {
                                            QNDemoLogger.e("UserScaleActivity", "wifi 配置code:" + code + ",msg:" + msg);
                                        }
                                    });

                                }
                            })
                            .create()
                            .show();
                }

                break;
            case R.id.connectBtn:
                if (mIsConnected) {
                    //已经连接,断开连接
                    this.doDisconnect();
                } else {
                    this.bleVerView.setText(R.string.scale_versions_waiting);
                    this.otaStatusView.setText("");
                    //断开连接,就开始连接
                    mDatas.clear();
                    listAdapter.notifyDataSetChanged();
                    connectQnWspDevice(mBleDevice);
                }
                break;
            case R.id.back_tv:
                doDisconnect();
                finish();
                break;
            case R.id.ota9Btn: {
                QNBleApi.getInstance(UserScaleActivity.this).applyOta(fileToByteArray(getUfwFile(UserScaleActivity.this, "v08.ufw")),
                        new QNResultCallback() {
                            @Override
                            public void onResult(int code, String msg) {
                                QNDemoLogger.d("UserScaleActivity", "调用ota9Btn " + code + " " + msg);
                                otaStatusView.setText("调用ota9Btn " + code + " " + msg);
                            }
                        });
                break;
            }
            case R.id.ota10Btn: {
                QNBleApi.getInstance(UserScaleActivity.this).applyOta(fileToByteArray(getUfwFile(UserScaleActivity.this, "v20.ufw")),
                        new QNResultCallback() {
                            @Override
                            public void onResult(int code, String msg) {
                                QNDemoLogger.d("UserScaleActivity", "调用ota10Btn " + code + " " + msg);
                                otaStatusView.setText("调用ota10Btn " + code + " " + msg);
                            }
                        });
                break;
            }
        }
    }

    public static byte[] file2buf(File file) {
        byte[] buffer = null;
        try {
            if (!file.exists()) {
                return null;
            }

            FileInputStream fis = new FileInputStream(file);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] b = new byte[1024];
            int len = -1;
            while ((len = fis.read(b)) != -1) {
                bos.write(b, 0, len);
            }
            fis.close();
            bos.close();
            buffer = bos.toByteArray();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return buffer;
    }

    private void doDisconnect() {
        mQNBleApi.disconnectDevice(mBleDevice, new QNResultCallback() {
            @Override
            public void onResult(int code, String msg) {
                QNDemoLogger.d("UserScaleActivity", "断开连接设备返回:" + msg);
            }
        });
    }

    @OnClick({R.id.stroteDataTest})
    public void onViewClicked(View view) {
        if (view.getId() == R.id.stroteDataTest) {/**
         *  用户获取到服务器的数据用此API进行测量数据的生成（The data acquired by the user to the server is generated using this API for measurement data）
         */

               /* hmac="3F828A0207EB762F0D12E1ED5345AF7D6907304A74A45990B254256AC08DAA76EEA778E4B50ACE92D47DA72DD7257F82734C33A56721D797FD932B3741E5C730F2901F7EFAA1755DD0683BABD0959BB1E82201C3B50B3E8A5360A3D57550CF446DC834B8FA2F0D16DA4C0797CC1C308E4253413D4AB90DC4093F8065199ABE8AB0C9D06E3172E511C54C7E5095BB92C753070DC0CEB5D64785C4577952B50465"
        // 解密后{"weight":25.35,"measure_time":"2019-05-06 14:02:51","mac":"F0:FE:6B:CB:75:6A","heart_rate":93,"resistance_50":1601,"resistance_500":65474,"model_id":"0005"}*/
            String hmac = "3F828A0207EB762F0D12E1ED5345AF7D6907304A74A45990B254256AC08DAA76EEA778E4B50ACE92D47DA72DD7257F82734C33A56721D797FD932B3741E5C730F2901F7EFAA1755DD0683BABD0959BB1E82201C3B50B3E8A5360A3D57550CF446DC834B8FA2F0D16DA4C0797CC1C308E4253413D4AB90DC4093F8065199ABE8AB0C9D06E3172E511C54C7E5095BB92C753070DC0CEB5D64785C4577952B50465";
            QNScaleData scaleData = mQNBleApi.generateScaleData(mQnUserScaleConfig.getCurUser(), "0005",
                    25.35, 1601, 65474, 93, hmac, new Date(1557122571000L));
            if (null != scaleData) {
                onReceiveScaleData(scaleData);
            }
        }
    }

    @OnClick({R.id.storageBtn})
    public void onStorageBtnClicked(View view) {
        startActivity(StorageDataActivity.getCallIntent(this));
    }

    @OnClick({R.id.measureHmacBtn})
    public void onMeasureHmacBtnClicked(View view) {
        if (!TextUtils.isEmpty(measureHmac)) {
            Utils.copyToClipboard(this, measureHmac);
            ToastMaker.show(this, "复制成功");
        }
    }

    @OnClick(R.id.updateUserScaleDatumDataBtn)
    public void onUpdateUserScaleDatumDataBtnClicked() {
        LinearLayout contentView = new LinearLayout(this);
        contentView.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        contentView.setPadding(padding, padding / 2, padding, 0);

        EditText userIndexInput = new EditText(this);
        userIndexInput.setHint("用户索引（1-8，必填）");
        userIndexInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        contentView.addView(userIndexInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        EditText weightInput = new EditText(this);
        weightInput.setHint("体重 kg（必填）");
        weightInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        contentView.addView(weightInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        EditText hmacInput = new EditText(this);
        hmacInput.setHint("Hmac（必填，可输入非法值进行调试）");
        hmacInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        hmacInput.setMinLines(3);
        hmacInput.setMaxLines(5);
        hmacInput.setGravity(android.view.Gravity.TOP);
        contentView.addView(hmacInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("更新用户基准数据")
                .setView(contentView)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", null)
                .create();
        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String userIndexText = userIndexInput.getText().toString().trim();
            String weightText = weightInput.getText().toString().trim();
            String hmac = hmacInput.getText().toString().trim();
            if (TextUtils.isEmpty(userIndexText) || TextUtils.isEmpty(weightText) || TextUtils.isEmpty(hmac)) {
                Toast.makeText(UserScaleActivity.this, "用户索引、体重和 Hmac 均为必填项", Toast.LENGTH_SHORT).show();
                return;
            }

            final int userIndex;
            final double weight;
            try {
                userIndex = Integer.parseInt(userIndexText);
                weight = Double.parseDouble(weightText);
            } catch (NumberFormatException e) {
                Toast.makeText(UserScaleActivity.this, "用户索引或体重格式不正确", Toast.LENGTH_SHORT).show();
                return;
            }
            if (userIndex < 1 || userIndex > 8) {
                Toast.makeText(UserScaleActivity.this, "用户索引范围为 1-8", Toast.LENGTH_SHORT).show();
                return;
            }
            if (weight <= 0 || Double.isNaN(weight) || Double.isInfinite(weight)) {
                Toast.makeText(UserScaleActivity.this, "体重必须为有效正数", Toast.LENGTH_SHORT).show();
                return;
            }

            Toast.makeText(UserScaleActivity.this, "已调用 updateUserScaleDatumData", Toast.LENGTH_SHORT).show();
            QNDemoLogger.d(TAG, "调用 updateUserScaleDatumData, userIndex=" + userIndex + ", weight=" + weight);
            mQNBleApi.updateUserScaleDatumData(userIndex, weight, hmac, new QNResultCallback() {
                @Override
                public void onResult(int code, String msg) {
                    QNDemoLogger.d(TAG, "updateUserScaleDatumData 返回: code=" + code + ", msg=" + msg);
                    Toast.makeText(UserScaleActivity.this,
                            "updateUserScaleDatumData: " + code + " " + msg, Toast.LENGTH_SHORT).show();
                }
            });
            dialog.dismiss();
        }));
        dialog.show();
    }

    @OnClick(R.id.setEmptyHmacBtn)
    public void onSetEmptyHmacBtnClicked() {
        QNUser curUser = mQnUserScaleConfig == null ? null : mQnUserScaleConfig.getCurUser();
        if (curUser == null) {
            Toast.makeText(this, "当前用户为空", Toast.LENGTH_SHORT).show();
            return;
        }

        userHmacInput.setText("");
        curUser.setHmac("");
        updateUserHmacState(curUser);
        Toast.makeText(this, "已设置连接参数为空串", Toast.LENGTH_SHORT).show();
        QNDemoLogger.d(TAG, "设置QNUser.hmac为空串");
    }

    @OnClick({R.id.reCalcBtn})
    public void onReCalcBtnClicked(View view) {
        LinearLayout contentView = new LinearLayout(this);
        contentView.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        contentView.setPadding(padding, padding / 2, padding, 0);

        EditText recalcHmacInput = new EditText(this);
        recalcHmacInput.setHint("准备重算的Hmac（可空，默认当前测量Hmac）");
        recalcHmacInput.setMinLines(3);
        recalcHmacInput.setMaxLines(5);
        recalcHmacInput.setGravity(android.view.Gravity.TOP);
        contentView.addView(recalcHmacInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        EditText lastHmacInput = new EditText(this);
        lastHmacInput.setHint("上一条八电极Hmac（可空）");
        lastHmacInput.setMinLines(3);
        lastHmacInput.setMaxLines(5);
        lastHmacInput.setGravity(android.view.Gravity.TOP);
        LinearLayout.LayoutParams lastHmacParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lastHmacParams.topMargin = padding;
        contentView.addView(lastHmacInput, lastHmacParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("重新计算")
                .setView(contentView)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", null)
                .create();
        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String recalcHmac = recalcHmacInput.getText().toString().trim();
            String lastHmac = lastHmacInput.getText().toString().trim();

            if (TextUtils.isEmpty(recalcHmac)) {
                recalcHmac = measureHmac;
            }
            if (TextUtils.isEmpty(recalcHmac)) {
                Toast.makeText(UserScaleActivity.this, "准备重算的Hmac为空", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                //先备份一下
                String oldHmac = mQnUserScaleConfig.getCurUser().getHmac();
                mQnUserScaleConfig.getCurUser().setHmac(lastHmac);
                QNScaleData qnScaleData = mQNBleApi.calculateScaleDataByHmac(mQnUserScaleConfig.getCurUser(), recalcHmac);
                if (null != qnScaleData) {
                    onReceiveScaleData(qnScaleData);
                    dialog.dismiss();
                } else {
                    Toast.makeText(UserScaleActivity.this, "重算失败", Toast.LENGTH_SHORT).show();
                }
                //设置回来
                mQnUserScaleConfig.getCurUser().setHmac(oldHmac);
            } catch (Exception e) {
                QNDemoLogger.d("InputDialog", "用户输入出错: " + e);
                Toast.makeText(UserScaleActivity.this, "输入内容不合法", Toast.LENGTH_SHORT).show();
            }
        }));
        dialog.show();
    }


    @BindView(R.id.generateBtn)
    Button generateBtn;

    @OnClick({R.id.generateBtn})
    public void onGenerateBtnClicked(View view) {
        LinearLayout contentView = new LinearLayout(this);
        contentView.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        contentView.setPadding(padding, padding / 2, padding, 0);

        EditText hmacInput = new EditText(this);
        hmacInput.setHint("存储数据Hmac（必填）");
        hmacInput.setMinLines(3);
        hmacInput.setMaxLines(5);
        hmacInput.setGravity(android.view.Gravity.TOP);
        contentView.addView(hmacInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        EditText lastEightHmacInput = new EditText(this);
        lastEightHmacInput.setHint("上一条八电极Hmac（可空）");
        lastEightHmacInput.setMinLines(3);
        lastEightHmacInput.setMaxLines(5);
        lastEightHmacInput.setGravity(android.view.Gravity.TOP);
        LinearLayout.LayoutParams lastHmacParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lastHmacParams.topMargin = padding;
        contentView.addView(lastEightHmacInput, lastHmacParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("根据Hmac生成数据")
                .setView(contentView)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", null)
                .create();
        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String hmac = hmacInput.getText().toString().trim();
            String lastEightHmac = lastEightHmacInput.getText().toString().trim();
            if (TextUtils.isEmpty(hmac)) {
                Toast.makeText(UserScaleActivity.this, "存储数据Hmac为空", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                HmacData hmacData = mQNBleApi.data(hmac);
                if (hmacData == null) {
                    Toast.makeText(UserScaleActivity.this, "存储数据Hmac不合法", Toast.LENGTH_SHORT).show();
                    return;
                }

                //先备份一下
                String oldHmac = mQnUserScaleConfig.getCurUser().getHmac();
                mQnUserScaleConfig.getCurUser().setHmac(lastEightHmac);

                QNScaleStoreData qnScaleStoreData = new QNScaleStoreData();
                qnScaleStoreData.setUser(mQnUserScaleConfig.getCurUser());
                qnScaleStoreData.buildStoreData(hmacData.getWeight(), new Date(hmacData.getMeasureTime() * 1000L),
                        hmacData.getMac(), hmac, new QNResultCallback() {
                            @Override
                            public void onResult(int code, String msg) {
                                QNDemoLogger.d("onGenerateBtnClicked", "存储数据返回: " + code + " " + msg);
                            }
                        });
                QNScaleData qnScaleData = qnScaleStoreData.generateScaleData();

                //设置回来
                mQnUserScaleConfig.getCurUser().setHmac(oldHmac);

                if (null != qnScaleData) {
                    onReceiveScaleData(qnScaleData);
                    dialog.dismiss();
                } else {
                    Toast.makeText(UserScaleActivity.this, "生成数据失败", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                QNDemoLogger.d("InputDialog", "用户输入出错: " + e);
                Toast.makeText(UserScaleActivity.this, "输入内容不合法", Toast.LENGTH_SHORT).show();
            }
        }));
        dialog.show();
    }


    @Override
    public void onOTAStart(QNBleDevice device) {
        QNDemoLogger.d("UserScaleActivity", "onOTAStart:" + device.getMac());
    }

    @Override
    public void onOTAUpgrading(QNBleDevice device) {
        QNDemoLogger.d("UserScaleActivity", "onOTAUpgrading:" + device.getMac());
    }

    @Override
    public void onOTACompleted(QNBleDevice device) {
        QNDemoLogger.d("UserScaleActivity", "onOTACompleted:" + device.getMac());
    }

    @Override
    public void onOTAFailed(QNBleDevice device, int errorCode) {
        QNDemoLogger.d("UserScaleActivity", "onOTAFailed:" + device.getMac());
    }

    @Override
    public void onOTAProgress(QNBleDevice device, int progress, int otaStep) {
        QNDemoLogger.d("UserScaleActivity", "onOTAProgress:" + progress);
    }
}
