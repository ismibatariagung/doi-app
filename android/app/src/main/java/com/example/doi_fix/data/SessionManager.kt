package com.example.doi_fix.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val PREF_NAME = "user_session"
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = prefs.edit()

    companion object {
        const val KEY_IS_LOGGED_IN = "is_logged_in"
        const val KEY_USER_ID = "user_id"
        const val KEY_FULL_NAME = "full_name"
        const val KEY_EMAIL = "email"
        const val KEY_TOKEN = "user_token"
        const val KEY_PROFILE_IMAGE = "profile_image" // Kunci baru untuk foto profil
    }

    /**
     * Menyimpan sesi awal saat login
     */
    fun saveSession(userId: String, fullName: String, email: String, profileImage: String?) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putString(KEY_USER_ID, userId)
        editor.putString(KEY_FULL_NAME, fullName)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_PROFILE_IMAGE, profileImage) // Simpan foto di sini juga
        editor.apply()
    }

    /**
     * FUNGSI BARU: Memperbarui Nama Lengkap saja
     * Digunakan setelah berhasil update_profile di server
     */
    fun saveFullName(fullName: String) {
        editor.putString(KEY_FULL_NAME, fullName)
        editor.apply()
    }

    /**
     * FUNGSI BARU: Menyimpan Nama File Foto Profil
     * Berisi nama file dari database (contoh: profile_1_12345.jpg)
     */
    fun saveProfileImage(imagePath: String?) {
        editor.putString(KEY_PROFILE_IMAGE, imagePath)
        editor.apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun getFullName(): String? = prefs.getString(KEY_FULL_NAME, "Sobat DOI")

    /**
     * Alias untuk getFullName agar tetap sinkron dengan penggunaan di beberapa fragment
     */
    fun getUserName(): String? = getFullName()

    fun getEmail(): String? = prefs.getString(KEY_EMAIL, null)

    /**
     * FUNGSI BARU: Ambil Nama File Foto Profil
     */
    fun getProfileImage(): String? = prefs.getString(KEY_PROFILE_IMAGE, null)

    fun fetchAuthToken(): String? = prefs.getString(KEY_USER_ID, null)

    fun clearSession() {
        editor.clear()
        editor.apply()
    }
}