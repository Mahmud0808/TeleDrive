package com.drdisagree.teledrive.presentation.sharing.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.presentation.settings.SettingsGroup
import com.drdisagree.teledrive.presentation.settings.SettingsSectionTitle
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.sharing_nobody
import com.drdisagree.teledrive.resources.sharing_people
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PeopleList(
    members: List<DriveMember>,
    changing: Set<Long>,
    onView: (DriveMember) -> Unit,
    onEdit: (DriveMember) -> Unit,
    onRemove: (DriveMember) -> Unit
) {
    SettingsSectionTitle(stringResource(Res.string.sharing_people))

    if (members.isEmpty()) {
        Text(
            text = stringResource(Res.string.sharing_nobody),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        return
    }

    SettingsGroup {
        members.forEach { member ->
            add {
                MemberRow(
                    member = member,
                    changing = member.userId in changing,
                    onView = { onView(member) },
                    onEdit = { onEdit(member) },
                    onRemove = { onRemove(member) }
                )
            }
        }
    }
}
