package com.example.slotmachine

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.example.slotmachine.database.GameDatabase
import com.example.slotmachine.database.GameRepository
import com.example.slotmachine.database.UserRepository
import com.example.slotmachine.models.GameViewModel
import com.example.slotmachine.models.SoundManager
import com.example.slotmachine.utils.AvatarPicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: GameViewModel

    // UI элементы
    private lateinit var tvBalance: TextView
    private lateinit var etBet: EditText
    private lateinit var btnSpin: Button
    private lateinit var btnAutoSpin: Button
    private lateinit var btnAddMoney: Button
    private lateinit var tvResult: TextView
    private lateinit var slot1: TextView
    private lateinit var slot2: TextView
    private lateinit var slot3: TextView

    // Элементы бургер-меню
    private lateinit var drawerLayout: androidx.drawerlayout.widget.DrawerLayout
    private lateinit var btnMenu: ImageButton
    private lateinit var navView: LinearLayout
    private lateinit var ivAvatar: ImageView
    private lateinit var tvNavNickname: TextView
    private lateinit var tvNavEmail: TextView
    private lateinit var navLogin: TextView
    private lateinit var navLogout: TextView
    private lateinit var navProfile: TextView
    private lateinit var navStats: TextView
    private lateinit var navHistory: TextView
    private lateinit var navTop: TextView
    private lateinit var navSettings: TextView

    // Для работы с аватарками
    private var currentPhotoUri: Uri? = null

    private val handler = Handler(Looper.getMainLooper())

    // Контракты для работы с изображениями
    private val avatarPickerLauncher = registerForActivityResult(AvatarPickerContract()) { uri ->
        uri?.let {
            saveAvatar(it)
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && currentPhotoUri != null) {
            saveAvatar(currentPhotoUri!!)
        }
    }

    private val permissionsLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            showAvatarPickerDialog()
        } else {
            showError("Необходимы разрешения для доступа к фото")
        }
    }

    // Класс для выбора фото из галереи
    class AvatarPickerContract : ActivityResultContract<Unit, Uri?>() {
        override fun createIntent(context: android.content.Context, input: Unit): android.content.Intent {
            return android.content.Intent(android.content.Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                type = "image/*"
            }
        }

        override fun parseResult(resultCode: Int, intent: android.content.Intent?): Uri? {
            return if (resultCode == Activity.RESULT_OK) {
                intent?.data
            } else {
                null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Получаем или создаем ViewModel
        viewModel = ViewModelProvider(this)[GameViewModel::class.java]

        // Инициализируем базу данных
        val database = GameDatabase.getInstance(this)
        viewModel.gameRepository = GameRepository(database.gameDao())
        viewModel.userRepository = UserRepository(database.userDao())

        // Инициализируем звуки
        viewModel.soundManager = SoundManager(this)

        initViews()
        restoreUiState()
        setupClickListeners()
        setupNavigationListeners()

        // Автоматический вход для теста
        autoLogin()

        // Загружаем аватарку
        loadAvatar()

        // Запускаем фоновую музыку
        if (viewModel.isMusicEnabled) {
            handler.postDelayed({
                viewModel.soundManager.startBackgroundMusic()
            }, 100)
        }
    }

    private fun initViews() {
        // Основные элементы
        tvBalance = findViewById(R.id.tvBalance)
        etBet = findViewById(R.id.etBet)
        btnSpin = findViewById(R.id.btnSpin)
        btnAutoSpin = findViewById(R.id.btnAutoSpin)
        btnAddMoney = findViewById(R.id.btnAddMoney)
        tvResult = findViewById(R.id.tvResult)
        slot1 = findViewById(R.id.slot1)
        slot2 = findViewById(R.id.slot2)
        slot3 = findViewById(R.id.slot3)

        // Элементы бургер-меню
        drawerLayout = findViewById(R.id.drawerLayout)
        btnMenu = findViewById(R.id.btnMenu)
        navView = findViewById(R.id.navView)
        ivAvatar = findViewById(R.id.ivAvatar)
        tvNavNickname = findViewById(R.id.tvNavNickname)
        tvNavEmail = findViewById(R.id.tvNavEmail)
        navLogin = findViewById(R.id.navLogin)
        navLogout = findViewById(R.id.navLogout)
        navProfile = findViewById(R.id.navProfile)
        navStats = findViewById(R.id.navStats)
        navHistory = findViewById(R.id.navHistory)
        navTop = findViewById(R.id.navTop)
        navSettings = findViewById(R.id.navSettings)

        slot1.text = "🍇"
        slot2.text = "🍇"
        slot3.text = "🍇"

        // Открытие меню по кнопке
        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(navView)
        }
    }

    private fun restoreUiState() {
        slot1.text = viewModel.currentSlot1
        slot2.text = viewModel.currentSlot2
        slot3.text = viewModel.currentSlot3

        updateBalance()
        tvResult.text = viewModel.lastMessage

        btnSpin.isEnabled = !viewModel.isSpinning && !viewModel.isAutoSpinning
        btnAutoSpin.isEnabled = !viewModel.isSpinning && !viewModel.isAutoSpinning
        btnAddMoney.isEnabled = !viewModel.isSpinning && !viewModel.isAutoSpinning

        updateNavHeader()
    }

    private fun updateNavHeader() {
        if (viewModel.currentUser != null) {
            tvNavNickname.text = viewModel.currentUser!!.nickname
            tvNavEmail.text = viewModel.currentUser!!.email
            navLogin.visibility = View.GONE
            navLogout.visibility = View.VISIBLE
        } else {
            tvNavNickname.text = "Гость"
            tvNavEmail.text = ""
            navLogin.visibility = View.VISIBLE
            navLogout.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        btnSpin.setOnClickListener {
            if (!viewModel.isSpinning && !viewModel.isAutoSpinning) {
                val bet = etBet.text.toString().toIntOrNull() ?: 0
                if (bet > 0 && viewModel.user.balance >= bet) {
                    spin(bet)
                } else {
                    showError("Недостаточно средств или неверная ставка")
                }
            }
        }

        btnAutoSpin.setOnClickListener {
            if (!viewModel.isSpinning && !viewModel.isAutoSpinning) {
                showAutoSpinDialog()
            }
        }

        btnAddMoney.setOnClickListener {
            showAddMoneyDialog()
        }
    }

    private fun setupNavigationListeners() {
        navLogin.setOnClickListener {
            drawerLayout.closeDrawer(navView)
            showLoginDialog()
        }

        navLogout.setOnClickListener {
            viewModel.logout()
            updateNavHeader()
            ivAvatar.setImageResource(R.drawable.ic_default_avatar)
            drawerLayout.closeDrawer(navView)
            showError("Вы вышли из системы")
        }

        navProfile.setOnClickListener {
            drawerLayout.closeDrawer(navView)
            if (viewModel.currentUser != null) {
                showProfileDialog()
            } else {
                showLoginDialog()
            }
        }

        navStats.setOnClickListener {
            drawerLayout.closeDrawer(navView)
            showStatsDialog()
        }

        navHistory.setOnClickListener {
            drawerLayout.closeDrawer(navView)
            showHistoryDialog()
        }

        navTop.setOnClickListener {
            drawerLayout.closeDrawer(navView)
            if (viewModel.currentUser != null) {
                showTopWinsDialog()
            } else {
                showError("Сначала войдите в систему")
                showLoginDialog()
            }
        }

        navSettings.setOnClickListener {
            drawerLayout.closeDrawer(navView)
            showSettingsDialog()  // Открываем настройки
        }
    }

    private fun autoLogin() {
        CoroutineScope(Dispatchers.Main).launch {
            // Пытаемся войти как тестовый пользователь
            var success = viewModel.login("test@test.com", "123456")
            if (!success) {
                // Если нет - регистрируем
                success = viewModel.register("test@test.com", "Тестер", "123456")
                if (success) {
                    viewModel.login("test@test.com", "123456")
                }
            }
            updateNavHeader()
            loadAvatar()
            updateBalance()  //  ОТОБРАЖЕНИЕ БАЛАНСА
        }
    }

    private fun showLoginDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_login, null)
        val etEmail = dialogView.findViewById<EditText>(R.id.etEmail)
        val etPassword = dialogView.findViewById<EditText>(R.id.etPassword)

        AlertDialog.Builder(this)
            .setTitle("🔐 ВХОД В СИСТЕМУ")
            .setView(dialogView)
            .setPositiveButton("ВОЙТИ") { _, _ ->
                val email = etEmail.text.toString()
                val password = etPassword.text.toString()

                CoroutineScope(Dispatchers.Main).launch {
                    val success = viewModel.login(email, password)
                    if (success) {
                        updateNavHeader()
                        loadAvatar()
                        showError("Добро пожаловать, ${viewModel.currentUser!!.nickname}!")
                    } else {
                        showError("Неверный email или пароль")
                    }
                }
            }
            .setNeutralButton("РЕГИСТРАЦИЯ") { _, _ ->
                showRegisterDialog()
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
    }

    private fun showRegisterDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_register, null)
        val etEmail = dialogView.findViewById<EditText>(R.id.etEmail)
        val etNickname = dialogView.findViewById<EditText>(R.id.etNickname)
        val etPassword = dialogView.findViewById<EditText>(R.id.etPassword)
        val etConfirmPassword = dialogView.findViewById<EditText>(R.id.etConfirmPassword)

        AlertDialog.Builder(this)
            .setTitle("📝 РЕГИСТРАЦИЯ")
            .setView(dialogView)
            .setPositiveButton("ЗАРЕГИСТРИРОВАТЬСЯ") { _, _ ->
                val email = etEmail.text.toString()
                val nickname = etNickname.text.toString()
                val password = etPassword.text.toString()
                val confirmPassword = etConfirmPassword.text.toString()

                if (password != confirmPassword) {
                    showError("Пароли не совпадают")
                    return@setPositiveButton
                }

                CoroutineScope(Dispatchers.Main).launch {
                    val success = viewModel.register(email, nickname, password)
                    if (success) {
                        showError("Регистрация успешна! Теперь войдите.")
                        showLoginDialog()
                    } else {
                        showError("Email уже существует")
                    }
                }
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
    }

    private fun showProfileDialog() {
        val user = viewModel.currentUser ?: return

        val dialogView = layoutInflater.inflate(R.layout.dialog_profile, null)

        // Заполняем информацию
        dialogView.findViewById<TextView>(R.id.tvProfileEmail).text = "📧 Email: ${user.email}"
        dialogView.findViewById<TextView>(R.id.tvProfileNickname).text = "👤 Никнейм: ${user.nickname}"
        dialogView.findViewById<TextView>(R.id.tvProfileDate).text = "📅 Зарегистрирован: ${
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(user.createdAt))
        }"

        // Загружаем аватарку
        val ivProfileAvatar = dialogView.findViewById<ImageView>(R.id.ivProfileAvatar)
        if (user.avatarUri != null) {
            try {
                Glide.with(this)
                    .load(Uri.parse(user.avatarUri))
                    .circleCrop()
                    .placeholder(R.drawable.ic_default_avatar)
                    .error(R.drawable.ic_default_avatar)
                    .into(ivProfileAvatar)
            } catch (e: Exception) {
                ivProfileAvatar.setImageResource(R.drawable.ic_default_avatar)
            }
        }

        // Кнопка смены аватарки
        dialogView.findViewById<View>(R.id.btnChangeAvatar).setOnClickListener {
            showAvatarPickerDialog()
        }

        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("OK", null)
            .setNeutralButton("ВЫЙТИ") { _, _ ->
                viewModel.logout()
                updateNavHeader()
                ivAvatar.setImageResource(R.drawable.ic_default_avatar)
                showError("Вы вышли из системы")
            }
            .show()
    }

    private fun showAvatarPickerDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_avatar_picker, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .show()

        dialogView.findViewById<View>(R.id.btnChooseGallery).setOnClickListener {
            dialog.dismiss()
            pickImageFromGallery()
        }

        dialogView.findViewById<View>(R.id.btnTakePhoto).setOnClickListener {
            dialog.dismiss()
            takePhotoWithCamera()
        }

        dialogView.findViewById<View>(R.id.btnRemoveAvatar).setOnClickListener {
            dialog.dismiss()
            removeAvatar()
        }
    }

    private fun pickImageFromGallery() {
        if (AvatarPicker.hasPermissions(this)) {
            avatarPickerLauncher.launch(Unit)
        } else {
            permissionsLauncher.launch(AvatarPicker.getRequiredPermissions())
        }
    }

    private fun takePhotoWithCamera() {
        try {
            val file = AvatarPicker.createImageFile(this)
            currentPhotoUri = AvatarPicker.getCameraUri(this, file)
            cameraLauncher.launch(currentPhotoUri!!)
        } catch (e: Exception) {
            showError("Не удалось запустить камеру")
        }
    }

    private fun saveAvatar(uri: Uri) {
        try {
            // Сохраняем URI в базу данных
            CoroutineScope(Dispatchers.Main).launch {
                viewModel.currentUser?.let { user ->
                    viewModel.userRepository.updateAvatar(user.email, uri.toString())

                    // Обновляем аватарку в UI
                    Glide.with(this@MainActivity)
                        .load(uri)
                        .circleCrop()
                        .placeholder(R.drawable.ic_default_avatar)
                        .error(R.drawable.ic_default_avatar)
                        .into(ivAvatar)

                    showError("Аватарка обновлена!")
                }
            }
        } catch (e: Exception) {
            showError("Не удалось сохранить аватарку")
        }
    }

    private fun removeAvatar() {
        CoroutineScope(Dispatchers.Main).launch {
            viewModel.currentUser?.let { user ->
                viewModel.userRepository.updateAvatar(user.email, null)

                // Ставим стандартную аватарку
                ivAvatar.setImageResource(R.drawable.ic_default_avatar)

                showError("Аватарка удалена")
            }
        }
    }

    private fun loadAvatar() {
        viewModel.currentUser?.avatarUri?.let { uriString ->
            try {
                val uri = Uri.parse(uriString)
                Glide.with(this)
                    .load(uri)
                    .circleCrop()
                    .placeholder(R.drawable.ic_default_avatar)
                    .error(R.drawable.ic_default_avatar)
                    .into(ivAvatar)
            } catch (e: Exception) {
                ivAvatar.setImageResource(R.drawable.ic_default_avatar)
            }
        } ?: run {
            ivAvatar.setImageResource(R.drawable.ic_default_avatar)
        }
    }

    private fun showSettingsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_settings, null)

        // Находим элементы
        val switchMusic = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchMusic)
        val switchSound = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchSound)
        val switchVibration = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchVibration)
        val switchAutoSave = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchAutoSave)
        val seekBarMusic = dialogView.findViewById<SeekBar>(R.id.seekBarMusic)
        val seekBarSound = dialogView.findViewById<SeekBar>(R.id.seekBarSound)
        val tvMusicVolume = dialogView.findViewById<TextView>(R.id.tvMusicVolume)
        val tvSoundVolume = dialogView.findViewById<TextView>(R.id.tvSoundVolume)
        val btnSave = dialogView.findViewById<Button>(R.id.btnSaveSettings)
        val btnReset = dialogView.findViewById<Button>(R.id.btnResetSettings)
        val btnClose = dialogView.findViewById<Button>(R.id.btnCloseSettings)

        // Устанавливаем текущие значения
        switchMusic.isChecked = viewModel.isMusicEnabled
        switchSound.isChecked = viewModel.isSoundEnabled
        switchVibration.isChecked = true // По умолчанию
        switchAutoSave.isChecked = true // По умолчанию

        // Ползунки громкости
        seekBarMusic.progress = 50
        seekBarSound.progress = 50
        tvMusicVolume.text = "50%"
        tvSoundVolume.text = "50%"

        // Обновление текста при изменении ползунков
        seekBarMusic.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvMusicVolume.text = "$progress%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekBarSound.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvSoundVolume.text = "$progress%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Создаем диалог
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        // 👇 Кнопка сохранения
        btnSave.setOnClickListener {
            viewModel.isMusicEnabled = switchMusic.isChecked
            viewModel.isSoundEnabled = switchSound.isChecked

            if (viewModel.isMusicEnabled) {
                viewModel.soundManager.resumeBackgroundMusic()
            } else {
                viewModel.soundManager.pauseBackgroundMusic()
            }

            if (!viewModel.isSoundEnabled) {
                viewModel.soundManager.stopAllSounds()
            }

            Toast.makeText(this, "✅ Настройки сохранены", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        // 👇 Кнопка сброса
        btnReset.setOnClickListener {
            switchMusic.isChecked = true
            switchSound.isChecked = true
            switchVibration.isChecked = true
            switchAutoSave.isChecked = true
            seekBarMusic.progress = 50
            seekBarSound.progress = 50
            tvMusicVolume.text = "50%"
            tvSoundVolume.text = "50%"

            Toast.makeText(this, "↺ Настройки сброшены", Toast.LENGTH_SHORT).show()
        }

        // 👇 Кнопка закрытия
        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showStatsDialog() {
        if (viewModel.currentUser == null) {
            showError("Сначала войдите в систему")
            showLoginDialog()
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_stats, null)

        CoroutineScope(Dispatchers.Main).launch {
            val stats = viewModel.getUserStats()
            val games = viewModel.getUserGames()

            // Заполняем данные
            dialogView.findViewById<TextView>(R.id.tvStatsNickname).text =
                "👤 ${viewModel.currentUser!!.nickname}"

            if (stats != null) {
                dialogView.findViewById<TextView>(R.id.tvMaxWin).text = "${stats.maxWin} 💰"
                dialogView.findViewById<TextView>(R.id.tvTotalSpins).text = stats.totalSpins.toString()
                dialogView.findViewById<TextView>(R.id.tvTotalWins).text = stats.totalWins.toString()
                dialogView.findViewById<TextView>(R.id.tvBestMultiplier).text = "x${stats.biggestMultiplier}"
                dialogView.findViewById<TextView>(R.id.tvTotalWon).text = "${stats.totalWon} 💰"

                val bestWin = games.maxByOrNull { it.winnings }
                if (bestWin != null) {
                    val multiplier = bestWin.winnings / bestWin.bet
                    dialogView.findViewById<TextView>(R.id.tvBestWinDetails).text =
                        "${bestWin.result1}${bestWin.result2}${bestWin.result3} | x$multiplier"
                } else {
                    dialogView.findViewById<TextView>(R.id.tvBestWinDetails).text = "Сделайте первую ставку!"
                }
            } else {
                dialogView.findViewById<TextView>(R.id.tvMaxWin).text = "0 💰"
                dialogView.findViewById<TextView>(R.id.tvTotalSpins).text = "0"
                dialogView.findViewById<TextView>(R.id.tvTotalWins).text = "0"
                dialogView.findViewById<TextView>(R.id.tvBestMultiplier).text = "x0"
                dialogView.findViewById<TextView>(R.id.tvTotalWon).text = "0 💰"
                dialogView.findViewById<TextView>(R.id.tvBestWinDetails).text = "Сделайте первую ставку!"
            }

            val dialog = AlertDialog.Builder(this@MainActivity)
                .setView(dialogView)
                .setCancelable(true)
                .create()

            dialog.setButton(AlertDialog.BUTTON_POSITIVE, "ОТЛИЧНО") { _, _ ->
                dialog.dismiss()
            }

            dialog.setButton(AlertDialog.BUTTON_NEUTRAL, "ИСТОРИЯ") { _, _ ->
                dialog.dismiss()
                showHistoryDialog()
            }

            dialog.show()
        }
    }

    private fun showHistoryDialog() {
        if (viewModel.currentUser == null) {
            showError("Сначала войдите в систему")
            showLoginDialog()
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_history, null)
        val historyContainer = dialogView.findViewById<LinearLayout>(R.id.historyContainer)
        val btnClose = dialogView.findViewById<Button>(R.id.btnCloseHistory)
        val btnTopWins = dialogView.findViewById<Button>(R.id.btnViewTopWins)

        CoroutineScope(Dispatchers.Main).launch {
            val games = viewModel.getUserGames()

            if (games.isEmpty()) {
                showError("История игр пуста")
                return@launch
            }

            historyContainer.removeAllViews()

            val recentGames = if (games.size > 10) games.subList(0, 10) else games

            recentGames.forEach { game ->
                val itemView = layoutInflater.inflate(R.layout.item_game_history, null)

                val date = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(game.date))
                itemView.findViewById<TextView>(R.id.tvGameDate).text = date
                itemView.findViewById<TextView>(R.id.tvGameSymbols).text =
                    "${game.result1} ${game.result2} ${game.result3}"
                itemView.findViewById<TextView>(R.id.tvGameBet).text = "Ставка: ${game.bet}"

                if (game.isWin) {
                    itemView.findViewById<TextView>(R.id.tvGameWinnings).text = "+${game.winnings}"
                    itemView.findViewById<TextView>(R.id.tvGameWinnings).setTextColor(getColor(android.R.color.holo_green_dark))
                } else {
                    itemView.findViewById<TextView>(R.id.tvGameWinnings).visibility = View.GONE
                }

                historyContainer.addView(itemView)
            }

            val dialog = AlertDialog.Builder(this@MainActivity)
                .setView(dialogView)
                .setCancelable(true)
                .create()

            btnClose.setOnClickListener {
                dialog.dismiss()
            }

            btnTopWins.setOnClickListener {
                dialog.dismiss()
                showTopWinsDialog()
            }

            dialog.show()
        }
    }

    private fun showTopWinsDialog() {
        if (viewModel.currentUser == null) {
            showError("Сначала войдите в систему")
            showLoginDialog()
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_top_wins, null)
        val topContainer = dialogView.findViewById<LinearLayout>(R.id.topWinsContainer)
        val btnClose = dialogView.findViewById<Button>(R.id.btnCloseTopWins)

        CoroutineScope(Dispatchers.Main).launch {
            val topWins = viewModel.getUserTopWins()

            if (topWins.isEmpty()) {
                showError("Нет выигрышей")
                return@launch
            }

            topContainer.removeAllViews()

            topWins.forEachIndexed { index, game ->
                val itemView = layoutInflater.inflate(R.layout.item_top_win, null)

                val multiplier = game.winnings / game.bet
                val date = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(game.date))

                itemView.findViewById<TextView>(R.id.tvTopPosition).text = (index + 1).toString()
                itemView.findViewById<TextView>(R.id.tvTopWinnings).text = "${game.winnings} 💰"
                itemView.findViewById<TextView>(R.id.tvTopMultiplier).text = "x$multiplier"
                itemView.findViewById<TextView>(R.id.tvTopSymbols).text =
                    "${game.result1}${game.result2}${game.result3}"
                itemView.findViewById<TextView>(R.id.tvTopBet).text = "Ставка: ${game.bet}"
                itemView.findViewById<TextView>(R.id.tvTopDate).text = date

                topContainer.addView(itemView)
            }

            val dialog = AlertDialog.Builder(this@MainActivity)
                .setView(dialogView)
                .setCancelable(true)
                .create()

            btnClose.setOnClickListener {
                dialog.dismiss()
            }

            dialog.show()
        }
    }

    private fun spin(bet: Int) {
        viewModel.isSpinning = true
        viewModel.lastBet = bet

        setButtonsEnabled(false)

        viewModel.user.balance -= bet
        updateBalance()

        var spinCount = 0
        val maxSpins = 10

        val spinRunnable = object : Runnable {
            override fun run() {
                if (spinCount < maxSpins) {
                    val slot1Emoji = viewModel.slotMachine.getRandomSlot().emoji
                    val slot2Emoji = viewModel.slotMachine.getRandomSlot().emoji
                    val slot3Emoji = viewModel.slotMachine.getRandomSlot().emoji

                    viewModel.currentSlot1 = slot1Emoji
                    viewModel.currentSlot2 = slot2Emoji
                    viewModel.currentSlot3 = slot3Emoji

                    slot1.text = viewModel.currentSlot1
                    slot2.text = viewModel.currentSlot2
                    slot3.text = viewModel.currentSlot3

                    if (viewModel.isSoundEnabled && spinCount % 3 == 0) {
                        when (slot1Emoji) {
                            "🍇" -> viewModel.soundManager.playGrapeSound()
                            "🍌" -> viewModel.soundManager.playBananaSound()
                        }
                    }

                    spinCount++
                    val delay = when {
                        spinCount < 4 -> 100L
                        spinCount < 7 -> 150L
                        else -> 200L
                    }
                    handler.postDelayed(this, delay)
                } else {
                    viewModel.lastResults = viewModel.slotMachine.spin()

                    viewModel.currentSlot1 = viewModel.lastResults!![0].emoji
                    viewModel.currentSlot2 = viewModel.lastResults!![1].emoji
                    viewModel.currentSlot3 = viewModel.lastResults!![2].emoji

                    slot1.text = viewModel.currentSlot1
                    slot2.text = viewModel.currentSlot2
                    slot3.text = viewModel.currentSlot3

                    if (viewModel.isSoundEnabled) {
                        handler.postDelayed({
                            when (viewModel.currentSlot1) {
                                "🍇" -> viewModel.soundManager.playGrapeSound()
                                "🍌" -> viewModel.soundManager.playBananaSound()
                            }
                        }, 50)

                        handler.postDelayed({
                            when (viewModel.currentSlot2) {
                                "🍇" -> viewModel.soundManager.playGrapeSound()
                                "🍌" -> viewModel.soundManager.playBananaSound()
                            }
                        }, 150)

                        handler.postDelayed({
                            when (viewModel.currentSlot3) {
                                "🍇" -> viewModel.soundManager.playGrapeSound()
                                "🍌" -> viewModel.soundManager.playBananaSound()
                            }
                        }, 250)
                    }

                    viewModel.lastWinnings = viewModel.slotMachine.calculateWinnings(
                        viewModel.lastResults!!,
                        bet
                    )

                    if (viewModel.lastWinnings > 0) {
                        viewModel.user.balance += viewModel.lastWinnings
                        viewModel.lastMessage = "🎉 ВЫИГРЫШ: ${viewModel.lastWinnings} 🎉"

                        if (viewModel.isSoundEnabled) {
                            handler.postDelayed({
                                viewModel.soundManager.playWinSound()
                            }, 400)
                        }
                    } else {
                        viewModel.lastMessage = "😢 ПРОИГРЫШ"

                        if (viewModel.isSoundEnabled) {
                            handler.postDelayed({
                                viewModel.soundManager.playLoseSound()
                            }, 400)
                        }
                    }

                    tvResult.text = viewModel.lastMessage
                    updateBalance()

                    // Сохраняем результат в базу данных
                    val results = arrayOf(
                        viewModel.currentSlot1,
                        viewModel.currentSlot2,
                        viewModel.currentSlot3
                    )
                    viewModel.saveGameResult(
                        bet,
                        results,
                        viewModel.lastWinnings,
                        viewModel.user.balance
                    )

                    if (viewModel.isAutoSpinning) {
                        viewModel.autoSpinCount++
                        if (viewModel.autoSpinCount < viewModel.autoSpinMax &&
                            viewModel.user.balance >= viewModel.autoSpinBet) {
                            handler.postDelayed({ spin(viewModel.autoSpinBet) }, 800)
                        } else {
                            stopAutoSpin()
                            if (viewModel.user.balance < viewModel.autoSpinBet) {
                                showError("💰 Недостаточно средств для автоспина!")
                            }
                        }
                    } else {
                        viewModel.isSpinning = false
                        setButtonsEnabled(true)
                    }
                }
            }
        }

        handler.post(spinRunnable)
    }

    private fun showAutoSpinDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_auto_spin, null)
        val etSpins = dialogView.findViewById<EditText>(R.id.etSpins)
        val etBetAmount = dialogView.findViewById<EditText>(R.id.etBetAmount)

        AlertDialog.Builder(this)
            .setTitle("🎰 АВТОМАТИЧЕСКАЯ ИГРА")
            .setMessage("Введите количество спинов и ставку")
            .setView(dialogView)
            .setPositiveButton("СТАРТ") { _, _ ->
                val spins = etSpins.text.toString().toIntOrNull() ?: 0
                val bet = etBetAmount.text.toString().toIntOrNull() ?: 0

                if (spins > 0 && bet > 0 && viewModel.user.balance >= bet) {
                    startAutoSpin(spins, bet)
                } else {
                    showError("Неверные параметры или недостаточно средств")
                }
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
    }

    private fun startAutoSpin(spins: Int, bet: Int) {
        viewModel.isAutoSpinning = true
        viewModel.autoSpinCount = 0
        viewModel.autoSpinMax = spins
        viewModel.autoSpinBet = bet

        setButtonsEnabled(false)

        viewModel.lastMessage = "🔄 АВТОСПИН: $spins вращений"
        tvResult.text = viewModel.lastMessage
        spin(bet)
    }

    private fun stopAutoSpin() {
        viewModel.isAutoSpinning = false
        viewModel.isSpinning = false
        setButtonsEnabled(true)

        if (viewModel.autoSpinCount >= viewModel.autoSpinMax) {
            viewModel.lastMessage = "✅ АВТОСПИН ЗАВЕРШЕН"
            tvResult.text = viewModel.lastMessage
        }
    }

    private fun showAddMoneyDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_money, null)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)

        AlertDialog.Builder(this)
            .setTitle("💰 ПОПОЛНЕНИЕ БАЛАНСА")
            .setMessage("Введите сумму для пополнения:")
            .setView(dialogView)
            .setPositiveButton("ПОПОЛНИТЬ") { _, _ ->
                val amount = etAmount.text.toString().toIntOrNull() ?: 0
                if (amount > 0) {
                    viewModel.user.balance += amount
                    updateBalance()
                    viewModel.lastMessage = "✅ Баланс пополнен на $amount"
                    tvResult.text = viewModel.lastMessage

                    // 👈 СОХРАНЯЕМ НОВЫЙ БАЛАНС В БД
                    viewModel.saveBalance()
                } else {
                    showError("Введите корректную сумму")
                }
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
    }

    private fun updateBalance() {
        tvBalance.text = "💰 БАЛАНС: ${viewModel.user.balance} 💰"
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        btnSpin.isEnabled = enabled
        btnAutoSpin.isEnabled = enabled
        btnAddMoney.isEnabled = enabled
    }

    override fun onPause() {
        super.onPause()
        viewModel.soundManager.pauseBackgroundMusic()
        viewModel.soundManager.stopAllSounds()
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.isMusicEnabled) {
            handler.postDelayed({
                viewModel.soundManager.resumeBackgroundMusic()
            }, 100)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        viewModel.soundManager.release()
    }
}