package com.example.myapplication.network
import com.example.myapplication.model.*

import com.example.myapplication.model.CaptchaResponse
import com.example.myapplication.model.LoginResponse
import com.example.myapplication.model.RegisterResponse
import com.example.myapplication.model.CheckTokenResponse
import com.example.myapplication.model.TodayInfoResponse
import com.example.myapplication.model.RechargeResponse
import com.example.myapplication.model.CheckTransferResponse
import com.example.myapplication.model.TransferResponse
import com.example.myapplication.model.UserInfoResponse
import com.example.myapplication.model.AccountListResponse
import com.example.myapplication.model.ChannelInfoResponse
import com.example.myapplication.model.AddAccountResponse
import com.example.myapplication.model.BankListResponse
import com.example.myapplication.model.OrderListResponse
import com.example.myapplication.model.CheckNewOrderResponse
import com.example.myapplication.model.BaseResponse
import com.example.myapplication.model.BaseDataResponse
import com.example.myapplication.model.TransListData
import com.example.myapplication.model.NoticeListData


import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface ApiService {
    // 1. 获取验证码接口
    @FormUrlEncoded
    @POST("common/captcha")
    suspend fun getCaptcha(@FieldMap params: Map<String, String>): CaptchaResponse

    // 2. 登录接口
    @FormUrlEncoded
    @POST("login/index")
    suspend fun login(@FieldMap params: Map<String, String>): LoginResponse

    // 3. 注册账号接口
    @FormUrlEncoded
    @POST("register/index")
    suspend fun register(@FieldMap params: Map<String, String>): RegisterResponse

    // 【新增】检查 Token 是否有效的接口
    @FormUrlEncoded
    @POST("index/check_token")
    suspend fun checkToken(@FieldMap params: Map<String, String>): CheckTokenResponse

    // 【新增】获取今日交易信息接口
    @FormUrlEncoded
    @POST("index/get_today_info")
    suspend fun getTodayInfo(@FieldMap params: Map<String, String>): TodayInfoResponse

    // 【新增】充值接口
    @FormUrlEncoded
    @POST("user/recharge")
    suspend fun recharge(@FieldMap params: Map<String, String>): RechargeResponse

    // 1. 获取用户信息接口
    @FormUrlEncoded
    @POST("user/info")
    suspend fun getUserInfo(@FieldMap params: Map<String, String>): UserInfoResponse

    // 【新增】检查是否允许转账接口
    @FormUrlEncoded
    @POST("user/check_allow_transfer")
    suspend fun checkAllowTransfer(@FieldMap params: Map<String, String>): CheckTransferResponse

    // 3. 提交转账接口
    @FormUrlEncoded
    @POST("user/transfer_money")
    suspend fun transferMoney(@FieldMap params: Map<String, String>): TransferResponse

    // 【新增】获取收款账号列表接口
    @FormUrlEncoded
    @POST("channel/list_account")
    suspend fun listAccount(@FieldMap params: Map<String, String>): AccountListResponse

    // 【新增】获取今日通道统计信息接口
    @FormUrlEncoded
    @POST("channel/list_channel_info")
    suspend fun listChannelInfo(@FieldMap params: Map<String, String>): ChannelInfoResponse

    // 【新增】添加收款账号接口
    @FormUrlEncoded
    @POST("channel/add_account")
    suspend fun addAccount(@FieldMap params: Map<String, String>): AddAccountResponse

    @FormUrlEncoded
    @POST("option/system_bank")
    suspend fun getBankList(@FieldMap params: Map<String, String>): BankListResponse

    // 【新增】修改最大接单数
    @FormUrlEncoded
    @POST("channel/change_account")
    suspend fun changeAccount(@FieldMap params: Map<String, String>): AddAccountResponse

    // 【新增】上架账号 (开启)
    @FormUrlEncoded
    @POST("channel/turn_on_account")
    suspend fun turnOnAccount(@FieldMap params: Map<String, String>): AddAccountResponse

    // 【新增】下架账号 (关闭)
    @FormUrlEncoded
    @POST("channel/turn_off_account")
    suspend fun turnOffAccount(@FieldMap params: Map<String, String>): AddAccountResponse

    @FormUrlEncoded
    @POST("channel/remove_account")
    suspend fun removeAccount(@FieldMap params: Map<String, String>): AddAccountResponse

    // 【新增】获取订单列表
    @FormUrlEncoded
    @POST("order/list")
    suspend fun getOrderList(@FieldMap params: Map<String, String>): OrderListResponse

    @FormUrlEncoded
    @POST("user/change_receive_order")
    suspend fun changeReceiveOrder(@FieldMap params: Map<String, String>): com.example.myapplication.model.AddAccountResponse


    // 确认收款
    @FormUrlEncoded
    @POST("order/comfirm_order")
    suspend fun comfirmOrder(@FieldMap params: Map<String, String>): com.example.myapplication.model.AddAccountResponse // 这里的返回值模型如果有通用BaseResponse可以用通用的

    // 暂停订单
    @FormUrlEncoded
    @POST("order/pause_order")
    suspend fun pauseOrder(@FieldMap params: Map<String, String>): com.example.myapplication.model.AddAccountResponse

    // 2. 检测订单
    @FormUrlEncoded
    @POST("order/check_new_order")
    suspend fun checkNewOrder(@FieldMap params: Map<String, String>): CheckNewOrderResponse

    // 修改交易密码
    @FormUrlEncoded
    @POST("user/change_password_api")
    suspend fun changeTransPassword(@FieldMap params: Map<String, String>): BaseResponse // 替换为你实际的返回模型类型

    // 修改登录密码
    @FormUrlEncoded
    @POST("user/change_password")
    suspend fun changeLoginPassword(@FieldMap params: Map<String, String>): BaseResponse

    // 修改联系方式
    @FormUrlEncoded
    @POST("user/change_phone")
    suspend fun changePhone(@FieldMap params: Map<String, String>): BaseResponse

    @FormUrlEncoded
    @POST("user/logout")
    suspend fun logout(@FieldMap params: Map<String, String>): BaseResponse

    // 获取佣金统计
    @FormUrlEncoded
    @POST("finance/get_commission_info")
    suspend fun getCommissionInfo(@FieldMap params: Map<String, String>): BaseDataResponse<CommissionInfoData>

    // 获取返佣明细列表
    @FormUrlEncoded
    @POST("finance/list_commission")
    suspend fun listCommission(@FieldMap params: Map<String, String>): BaseDataResponse<CommissionListData>

    // 获取我的下级列表
    @FormUrlEncoded
    @POST("user/list_sub_user")
    suspend fun listSubUser(@FieldMap params: Map<String, String>): BaseDataResponse<SubUserListData>
    // 获取交易明细列表
    @FormUrlEncoded
    @POST("finance/list_trans")
    suspend fun listTrans(@FieldMap params: Map<String, String>): BaseDataResponse<TransListData>

    @FormUrlEncoded
    @POST("notice/list_all")
    suspend fun getNoticeList(@FieldMap params: Map<String, String>): BaseDataResponse<NoticeListData>
}