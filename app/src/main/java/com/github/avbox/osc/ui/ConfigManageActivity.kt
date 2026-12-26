package com.github.avbox.osc.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.ViewModelProvider
import com.github.avbox.osc.R
import com.github.avbox.osc.ui.base.BaseActivity
import com.github.avbox.osc.io.LocalSourceTree
import com.github.avbox.osc.io.cancelLocalConfig
import com.github.avbox.osc.io.handleLocalConfigResult
import com.github.avbox.osc.io.handleLocalSourceTreeResult
import com.github.avbox.osc.io.importLocalSource
import com.github.avbox.osc.io.importPyFiles
import com.github.avbox.osc.io.startLocalConfig
import com.github.avbox.osc.ui.components.SheetHostScaffold
import com.github.avbox.osc.api.AppBootstrap
import com.github.avbox.osc.ui.page.ConfigManageScreen
import com.github.avbox.osc.ui.page.ConfigManageViewModel
import com.github.avbox.osc.ui.page.ConfigMode
import com.github.avbox.osc.ui.theme.AVBoxTheme
import com.github.avbox.osc.ui.theme.enableTransparentEdgeToEdge
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.PermissionHelper
import com.github.avbox.osc.util.SpiderStorageNotice

class ConfigManageActivity : BaseActivity() {

    companion object {
        private const val EXTRA_INITIAL_MODE = "initial_mode"

        fun start(context: Context) {
            start(context, ConfigMode.Vod)
        }

        /** 打开配置管理页并定位到指定标签页（点播/直播）。 */
        fun start(context: Context, mode: ConfigMode) {
            val intent = Intent(context, ConfigManageActivity::class.java).apply {
                putExtra(EXTRA_INITIAL_MODE, mode.name)
            }
            context.startActivity(intent)
        }
    }

    private val initialMode: ConfigMode by lazy {
        intent.getStringExtra(EXTRA_INITIAL_MODE)
            ?.let { runCatching { ConfigMode.valueOf(it) }.getOrNull() }
            ?: ConfigMode.Vod
    }

    private val configVm by lazy {
        ViewModelProvider(this, ConfigManageViewModel.defaultFactory())[ConfigManageViewModel::class.java]
    }

    private val localConfigLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                handleLocalConfigResult(this, uri) { needTree -> if (needTree) settleUnreachableSource(uri) }
            } else {
                cancelLocalConfig()
            }
        }

    private val sourceTreeLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            handleLocalSourceTreeResult(this, uri)
        }

    private var pyImportResult: ((count: Int) -> Unit)? = null

    private val pyFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                importPyFiles(this, listOf(uri)) { imported, _ -> finishPyImport(imported) }
            } else {
                pyImportResult = null
            }
        }

    private val pyBatchLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                val uris = LocalSourceTree.collectPyUris(applicationContext, uri)
                if (uris.isEmpty()) {
                    Toast.makeText(this, R.string.toast_py_no_file, Toast.LENGTH_SHORT).show()
                    pyImportResult = null
                } else {
                    importPyFiles(this, uris) { imported, _ -> finishPyImport(imported) }
                }
            } else {
                pyImportResult = null
            }
        }

    private fun finishPyImport(imported: List<Pair<String, String>>) {
        if (imported.isEmpty()) {
            Toast.makeText(this, R.string.toast_py_no_file, Toast.LENGTH_SHORT).show()
            pyImportResult = null
            return
        }
        configVm.addPySources(imported)
        Toast.makeText(
            this,
            getString(R.string.toast_py_imported, imported.size),
            Toast.LENGTH_SHORT,
        ).show()
        pyImportResult?.invoke(imported.size)
        pyImportResult = null
    }

    fun launchLocalConfig(onResult: (name: String, api: String) -> Unit) {
        startLocalConfig(localConfigLauncher) { name, api -> onResult(name, api) }
    }

    fun launchPyFile(onResult: (count: Int) -> Unit) {
        SpiderStorageNotice.suppress()
        pyImportResult = onResult
        pyFileLauncher.launch(arrayOf("*/*"))
    }

    fun launchPyBatch(onResult: (count: Int) -> Unit) {
        SpiderStorageNotice.suppress()
        pyImportResult = onResult
        pyBatchLauncher.launch(null)
    }

    private fun launchSourceTree() {
        SpiderStorageNotice.suppress()
        sourceTreeLauncher.launch(null)
    }

    private fun settleUnreachableSource(uri: Uri) {
        if (PermissionHelper.isStorageGranted(this)) {
            launchSourceTree()
            return
        }
        PermissionHelper.requestStorage(this) { granted, _ ->
            if (granted.isNullOrEmpty()) {
                launchSourceTree()
            } else {
                handleLocalConfigResult(this, uri) { needTree -> if (needTree) launchSourceTree() }
            }
        }
    }

    override fun shouldRefreshAutoSize(): Boolean = true

    override fun hideSysBar() {
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppBootstrap.start()
        if (savedInstanceState == null) handleViewIntent(intent)
    }

    override fun init() {
        enableTransparentEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                leavePage()
            }
        })
        findViewById<ComposeView>(R.id.compose_view).setContent {
            AVBoxTheme {
                SheetHostScaffold {
                    ConfigManageScreen(
                        onNavigateBack = { leavePage() },
                        initialMode = initialMode,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        importLocalSource(
            this,
            uri,
            onImported = { name, api ->
                if (configVm.addLocalSource(name, api)) {
                    Toast.makeText(this, R.string.toast_local_source_already_imported, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, getString(R.string.toast_local_source_imported, name), Toast.LENGTH_SHORT).show()
                }
            },
            onFailed = { unsupported ->
                val tip = if (unsupported) {
                    R.string.toast_local_source_unsupported
                } else {
                    R.string.toast_local_config_read_failed
                }
                Toast.makeText(this, getString(tip), Toast.LENGTH_SHORT).show()
            },
        )
    }

    private fun inForeignTask(): Boolean {
        val tasks = try {
            (getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.appTasks
        } catch (th: Throwable) {
            AppLog.e("ConfigManageActivity", th)
            null
        } ?: return false
        return tasks.none { it.taskInfo?.taskId == taskId }
    }

    private fun leavePage() {
        if (inForeignTask()) {
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            )
        }
        finish()
    }
}
