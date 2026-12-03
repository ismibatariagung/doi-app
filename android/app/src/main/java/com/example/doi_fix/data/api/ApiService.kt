package com.example.doi_fix.data.api

import com.example.doi_fix.data.model.ChatResponse
import com.example.doi_fix.data.model.HistoryResponse
import com.example.doi_fix.data.model.HomeDataResponse
import com.example.doi_fix.data.model.LoginResponse
import com.example.doi_fix.data.model.ScanNotaResponse
import com.example.doi_fix.data.model.ScanTransferResponse
import com.example.doi_fix.data.model.SimpleResponse
import com.example.doi_fix.data.model.StatsResponse
import com.example.doi_fix.data.model.WalletResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface ApiService {

    // 1. REGISTER: Tambah field full_name
    @FormUrlEncoded
    @POST("register.php")
    fun register(
        @Field("full_name") fullName: String, // BARU
        @Field("email") email: String,
        @Field("password") pass: String
    ): Call<SimpleResponse>

    // 2. GET WALLETS: Ganti return type jadi WalletResponse
    @FormUrlEncoded
    @POST("get_wallets.php") // Asumsi nama file PHP disesuaikan
    fun getWallets(@Field("user_id") userId: String): Call<WalletResponse>

    // 3. ADD WALLET: Sesuaikan parameter dengan tabel wallets
    @FormUrlEncoded
    @POST("add_wallet.php") // Asumsi nama file PHP disesuaikan
    fun addWallet(
        @Field("user_id") userId: String,
        @Field("wallet_name") walletName: String,
        @Field("wallet_type") walletType: String, // BARU
        @Field("balance") balance: String
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("login.php")
    fun login(
        @Field("email") email: String,
        @Field("password") password: String
    ): Call<LoginResponse>

    @FormUrlEncoded
    @POST("add_transaction.php")
    fun addTransaction(
        @Field("user_id") userId: String,
        @Field("amount") amount: String,
        @Field("type") type: String, // INCOME, EXPENSE, TRANSFER
        @Field("category") category: String,
        @Field("description") description: String,
        @Field("date") date: String,
        @Field("wallet_id") walletId: String,
        @Field("dest_wallet_id") destWalletId: String? // Boleh null
    ): Call<SimpleResponse>

    @Multipart
    @POST("scan_nota.php")
    fun scanNota(
        @Part image: MultipartBody.Part
    ): Call<ScanNotaResponse>

    @Multipart
    @POST("scan_transfer.php")
    fun scanTransfer(
        @Part image: MultipartBody.Part,
        @Part("user_id") userId: RequestBody // Kita butuh ID user untuk cek nama
    ): Call<ScanTransferResponse>

    @FormUrlEncoded
    @POST("get_home_data.php")
    fun getHomeData(
        @Field("user_id") userId: String
    ): Call<HomeDataResponse>

    @FormUrlEncoded
    @POST("get_statistics.php")
    fun getStatistics(
        @Field("user_id") userId: String,
        @Field("filter") filter: String // WEEK, MONTH, YEAR
    ): Call<StatsResponse>

    @GET("get_history.php")
    fun getHistory(
        @Query("user_id") userId: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("filter") filter: String,
        @Query("search") search: String?,
        @Query("date") date: String?
    ): Call<HistoryResponse>

    @Multipart
    @POST("add_transaction_with_image.php")
    fun addTransactionWithImage(
        @Part("user_id") userId: RequestBody,
        @Part("source_wallet_id") walletId: RequestBody,
        @Part("amount") amount: RequestBody,
        @Part("type") type: RequestBody,
        @Part("category") category: RequestBody,
        @Part("merchant_name") merchantName: RequestBody,
        @Part("notes") notes: RequestBody,
        @Part("transaction_date") date: RequestBody,
        @Part image: MultipartBody.Part?, // Nullable jika input manual tanpa gambar
        @Part("dest_wallet_id") destWalletId: RequestBody? = null // Khusus TRANSFER
    ): Call<SimpleResponse>

    @Multipart
    @POST("update_profile.php")
    fun updateProfile(
        @Part("user_id") userId: RequestBody,
        @Part("full_name") fullName: RequestBody,
        @Part image: MultipartBody.Part? // Nullable jika tidak ingin ganti foto
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("chat_consultant.php")
    fun chatConsultant(
        @Field("user_id") userId: String,
        @Field("message") message: String
    ): Call<ChatResponse>
}