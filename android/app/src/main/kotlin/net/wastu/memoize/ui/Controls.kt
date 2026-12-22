package net.wastu.memoize.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource

@Composable
fun AppIcon(
    @DrawableRes icon: Int,
    description: String? = null,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.material3.LocalContentColor.current
) {
    Icon(painterResource(icon), description, tint = tint)
}

@Composable
fun IconAction(@DrawableRes icon: Int, description: String, enabled: Boolean = true, action: () -> Unit) {
    IconButton(onClick = action, enabled = enabled) { AppIcon(icon, description) }
}

/** Single-choice row as an expressive connected button group; the checked segment rounds fully. */
@Composable
internal fun <T> ConnectedChoices(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    androidx.compose.foundation.layout.Row(
        androidx.compose.ui.Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                shapes = when {
                    options.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.size)
                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = androidx.compose.ui.Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) { Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

internal const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

internal fun requiresLocalNetworkPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 37) {
        return ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED
    }
    val info = runCatching {
        context.packageManager.getPermissionInfo(LOCAL_NETWORK_PERMISSION, 0)
    }.getOrNull() ?: return false
    val isRuntime = info.protection == PermissionInfo.PROTECTION_DANGEROUS
    if (!isRuntime) return false
    return ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED
}

internal fun formatConnectionError(error: Exception, fallback: String): String = when (error) {
    is java.net.SocketTimeoutException, is java.net.ConnectException ->
        "连接超时或被拒绝：请确认手机与服务器在同一局域网、已授予“本地网络”权限，且未开启 VPN 代理或路由器 AP 隔离。\n(${error.message ?: fallback})"
    else -> error.message ?: fallback
}
