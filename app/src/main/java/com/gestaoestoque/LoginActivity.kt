package com.gestaoestoque

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.gestaoestoque.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        applyTheme()

        super.onCreate(savedInstanceState)

        if (prefs.getBoolean("is_logged_in", false)) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            val user = binding.etUsername.text.toString().trim()
            val pass = binding.etPassword.text.toString().trim()

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val savedUser = prefs.getString("username", "admin") ?: "admin"
            val savedPass = prefs.getString("password", "admin123") ?: "admin123"

            if (user == savedUser && pass == savedPass) {
                prefs.edit().putBoolean("is_logged_in", true).apply()
                goToMain()
            } else {
                Toast.makeText(this, "Usuário ou senha incorretos", Toast.LENGTH_SHORT).show()
                binding.etPassword.text?.clear()
            }
        }

        binding.tvForgotPassword.setOnClickListener {
            showResetDialog()
        }

        binding.tvCreateAccount.setOnClickListener {
            showCreateAccountDialog()
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun applyTheme() {
        val isDark = prefs.getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun showResetDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Recuperar Senha")
        builder.setMessage("Usuário padrão: admin\nSenha padrão: admin123\n\nPara redefinir, crie uma nova conta.")
        builder.setPositiveButton("OK", null)
        builder.show()
    }

    private fun showCreateAccountDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_create_account, null)
        val etUser = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etNewUsername)
        val etPass = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etNewPassword)
        val etConfirm = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etConfirmPassword)

        AlertDialog.Builder(this)
            .setTitle("Criar Conta")
            .setView(view)
            .setPositiveButton("Criar") { _, _ ->
                val newUser = etUser?.text.toString().trim()
                val newPass = etPass?.text.toString().trim()
                val confirm = etConfirm?.text.toString().trim()

                when {
                    newUser.isEmpty() || newPass.isEmpty() ->
                        Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show()
                    newPass != confirm ->
                        Toast.makeText(this, "Senhas não conferem", Toast.LENGTH_SHORT).show()
                    newPass.length < 6 ->
                        Toast.makeText(this, "Senha deve ter ao menos 6 caracteres", Toast.LENGTH_SHORT).show()
                    else -> {
                        prefs.edit()
                            .putString("username", newUser)
                            .putString("password", newPass)
                            .apply()
                        Toast.makeText(this, "Conta criada! Faça login.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
