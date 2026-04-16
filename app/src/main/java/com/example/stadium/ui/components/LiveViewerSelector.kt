package com.example.stadium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.stadium.models.LiveViewerModel

@Composable
fun LiveViewerSelector(
    viewers: List<LiveViewerModel>,
    selectedViewerId: String?,
    isProducer: Boolean,
    onViewerSelected: (String) -> Unit,
    onViewerRemoved: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isProducer || viewers.isEmpty()) {
        return
    }

    Column(modifier = modifier) {
        Text(
            text = "Select Viewer to Go Live",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            viewers.forEach { viewer ->
                ViewerCard(
                    viewer = viewer,
                    isSelected = viewer.viewerId == selectedViewerId,
                    onTap = {
                        if (viewer.viewerId == selectedViewerId) {
                            onViewerRemoved()
                        } else {
                            onViewerSelected(viewer.viewerId)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ViewerCard(
    viewer: LiveViewerModel,
    isSelected: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) Color(0xFF4CAF50) else Color.LightGray
    val backgroundColor = if (isSelected) Color(0xFF4CAF50).copy(alpha = 0.1f) else Color.White
    val iconBackgroundColor = if (isSelected) Color(0xFF4CAF50) else Color(0xFF2196F3).copy(alpha = 0.2f)
    val iconColor = if (isSelected) Color.White else Color(0xFF2196F3)

    Box(
        modifier = modifier
            .width(80.dp)
            .height(100.dp)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .background(backgroundColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onTap)
            .then(
                if (isSelected) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(12.dp),
                        spotColor = Color(0xFF4CAF50).copy(alpha = 0.3f)
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconBackgroundColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = viewer.viewerName,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color(0xFF4CAF50) else Color.Black87,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f)
            )

            if (isSelected) {
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun LiveViewerRequestsPanel(
    pendingRequests: List<LiveViewerModel>,
    invitedViewers: List<LiveViewerModel>,
    onAcceptRequest: (String) -> Unit,
    onRejectRequest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pendingRequests.isEmpty() && invitedViewers.isEmpty()) {
        return
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFF8E1)
        ),
        border = BorderStroke(1.dp, Color(0xFFFFD54F))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            if (pendingRequests.isNotEmpty()) {
                Text(
                    text = "Live Requests (${pendingRequests.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                pendingRequests.forEach { viewer ->
                    RequestItem(
                        viewer = viewer,
                        onAccept = { onAcceptRequest(viewer.viewerId) },
                        onReject = { onRejectRequest(viewer.viewerId) },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                if (invitedViewers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (invitedViewers.isNotEmpty()) {
                Text(
                    text = "Pending Invites (${invitedViewers.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                invitedViewers.forEach { viewer ->
                    InviteItem(viewer = viewer)
                }
            }
        }
    }
}

@Composable
private fun RequestItem(
    viewer: LiveViewerModel,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color(0xFF2196F3),
                modifier = Modifier.size(20.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = viewer.viewerName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Requested to go live",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onAccept,
                    modifier = Modifier
                        .height(32.dp)
                        .padding(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text("Accept", fontSize = 12.sp)
                }

                Button(
                    onClick = onReject,
                    modifier = Modifier
                        .height(32.dp)
                        .padding(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF5350)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text("Reject", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun InviteItem(
    viewer: LiveViewerModel,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color(0xFFFFA500),
                modifier = Modifier.size(20.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = viewer.viewerName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Invite pending...",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color(0xFFFFA500)
            )
        }
    }
}

private fun Modifier.shadow(
    elevation: androidx.compose.ui.unit.Dp,
    shape: androidx.compose.foundation.shape.Shape,
    spotColor: Color
): Modifier = this.then(
    Modifier.background(
        color = spotColor,
        shape = shape
    )
)
