package com.example.ALin.data.weixin

import com.squareup.moshi.Json
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * 微信 OpeniLink API 接口定义（Retrofit）
 */
interface OpeniLinkApi {
    @GET("ilink/bot/get_bot_qrcode")
    suspend fun getLoginQr(@Query("bot_type") botType: Int = 3): QrResponse

    @GET("ilink/bot/get_qrcode_status")
    suspend fun checkLoginStatus(@Query("qrcode") qrcode: String): StatusResponse

    @Headers("AuthorizationType: ilink_bot_token")
    @POST("ilink/bot/getuploadurl")
    suspend fun getUploadUrl(
        @Header("Authorization") auth: String,
        @Header("X-WECHAT-UIN") uin: String,
        @Body request: GetUploadUrlRequest
    ): UploadUrlResponse

    @Headers("AuthorizationType: ilink_bot_token")
    @POST("ilink/bot/getupdates")
    suspend fun getUpdates(
        @Header("Authorization") auth: String,
        @Header("X-WECHAT-UIN") uin: String,
        @Body request: GetUpdatesRequest
    ): GetUpdatesResponse

    @Headers("AuthorizationType: ilink_bot_token")
    @POST("ilink/bot/sendmessage")
    suspend fun sendMessage(
        @Header("Authorization") auth: String,
        @Header("X-WECHAT-UIN") uin: String,
        @Body request: SendMessageRequest
    ): CommonResponse

    @POST("ilink/bot/channel_reset")
    suspend fun logout(): CommonResponse
}

data class BaseInfo(val channel_version: String)
data class BaseInfoRequest(val base_info: BaseInfo)

data class QrResponse(
    val ret: Int,
    val msg: String?,
    val qrcode: String?,
    @Json(name = "qrcode_img_content") val qrcodeImgContent: String?,
    @Json(name = "expire_time") val expireTime: Long?
)

data class UploadUrlResponse(
    val ret: Int? = null,
    val errcode: Int? = null,
    val errmsg: String? = null,
    @Json(name = "upload_param") val uploadParam: String? = null,
    @Json(name = "thumb_upload_param") val thumbUploadParam: String? = null
)

/**
 * 官方协议：getUploadUrl 请求体
 * 客户端本地生成 filekey、aeskey，计算文件 MD5 和加密后大小
 */
data class GetUploadUrlRequest(
    val base_info: BaseInfo,
    val filekey: String,
    @Json(name = "media_type") val mediaType: Int,
    @Json(name = "to_user_id") val toUserId: String,
    val rawsize: Long,
    val rawfilemd5: String,
    val filesize: Long,
    @Json(name = "no_need_thumb") val noNeedThumb: Boolean = true,
    val aeskey: String
)

data class StatusResponse(
    val ret: Int?,
    val status: String?,
    val nickname: String?,
    @Json(name = "bot_token") val botToken: String?,
    @Json(name = "ilink_bot_id") val ilinkBotId: String?,
    @Json(name = "ilink_user_id") val ilinkUserId: String?,
    val baseurl: String?,
    val credentials: Credentials?
)

data class Credentials(
    @Json(name = "bot_token") val bot_token: String,
    @Json(name = "ilink_bot_id") val ilink_bot_id: String,
    @Json(name = "ilink_user_id") val ilink_user_id: String
)

data class GetUpdatesRequest(val base_info: BaseInfo, val get_updates_buf: String)

data class GetUpdatesResponse(
    val ret: Int? = null,
    val errcode: Int? = null,
    val sync_buf: String? = null,
    val get_updates_buf: String? = null,
    val msg_list: List<ILinkMsg>? = null,
    val msgs: List<ILinkMsg>? = null
)

data class ILinkMsg(
    @Json(name = "msg_id") val msg_id: String?,
    @Json(name = "from_user_id") val from_user_id: String?,
    @Json(name = "to_user_id") val to_user_id: String?,
    @Json(name = "message_type") val message_type: Int?,
    @Json(name = "message_state") val message_state: Int?,
    @Json(name = "context_token") val context_token: String,
    @Json(name = "create_time_ms") val create_time_ms: Long?,
    @Json(name = "item_list") val item_list: List<MessageItem>?
)

data class MessageItem(
    val type: Int,
    @Json(name = "text_item") val text_item: TextItem?,
    @Json(name = "image_item") val image_item: ImageItem?,
    @Json(name = "voice_item") val voice_item: VoiceItem?,
    @Json(name = "file_item") val file_item: FileItem?,
    @Json(name = "video_item") val video_item: VideoItem?
)

data class TextItem(val text: String?)

data class ImageItem(
    val media: MediaInfo?,
    @Json(name = "thumb_media") val thumb_media: MediaInfo? = null,
    val url: String? = null,
    @Json(name = "mid_size") val mid_size: Long? = null
)

data class VoiceItem(val media: MediaInfo?, val text: String?)

data class FileItem(
    @Json(name = "file_name") val file_name: String?,
    val media: MediaInfo?,
    val len: String?
)

data class VideoItem(
    val media: MediaInfo?,
    @Json(name = "thumb_media") val thumb_media: MediaInfo?
)

data class MediaInfo(
    @Json(name = "encrypt_query_param") val encrypt_query_param: String?,
    @Json(name = "aes_key") val aes_key: String?,
    @Json(name = "encrypt_type") val encrypt_type: Int?
)

data class TextMsg(val content: String)

data class SendMessageRequest(
    val base_info: BaseInfo,
    val msg: MessageBody
)

data class MessageBody(
    val from_user_id: String = "",
    val to_user_id: String,
    val client_id: String,
    val message_type: Int,
    val message_state: Int,
    val context_token: String,
    val item_list: List<MessageItem>
)

data class CommonResponse(
    val ret: Int? = null,
    val errcode: Int? = null,
    val msg: String? = null,
    val errmsg: String? = null
)
