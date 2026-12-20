package me.blog.korn123.easydiary.presentation.components

import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun BottomToolBarContainer(
    modifier: Modifier = Modifier,
    isAutoPadding: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier =
            if (isAutoPadding) {
                modifier
                    .navigationBarsPadding() // 내부적으로 Modifier.windowInsetsPadding(WindowInsets.navigationBars) 호출
                    // navigationBarsPadding() 보다 우선 순위가 높음. API 30 미만은 ADJUST_RESIZE로 창 자체가
                    // 키보드 위로 리사이즈되므로 IME 인셋을 더하지 않는다 (MainBottomSheet 참고).
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Modifier.imePadding() else Modifier)
                    // 최소 5dp 패딩 유지
                    .padding(bottom = 5.dp)
            } else {
                modifier
            },
    ) {
        val scrollState = rememberScrollState()
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), // 우측정렬 + 간격
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomEnd) // Box 내부에서 우측 하단 배치
                    .horizontalScroll(scrollState), // 가로 스크롤 적용
        ) {
            Spacer(modifier = Modifier.width(5.dp))

            content()

            Spacer(modifier = Modifier.width(5.dp))
        }
    }
}
