package dev.expressive.calculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.expressive.calculator.CalcState
import dev.expressive.calculator.CalculatorLogic
import dev.expressive.calculator.DisplayFormat
import dev.expressive.calculator.Evaluator
import dev.expressive.calculator.Key
import java.text.DecimalFormatSymbols

private val StateSaver = listSaver<CalcState, Any>(
    save = { listOf(it.expression, it.justEvaluated) },
    restore = {
        val expr = it[0] as String
        CalcState(
            expression = expr,
            justEvaluated = it[1] as Boolean,
            preview = CalculatorLogic.previewOf(expr),
        )
    },
)

private enum class KeyStyle { Digit, Function, Operator, Clear, Equals }

private data class KeySpec(
    val key: Key,
    val label: String,
    val style: KeyStyle,
    val description: String,
)

@Composable
fun CalculatorScreen() {
    var state by rememberSaveable(stateSaver = StateSaver) { mutableStateOf(CalcState()) }
    val symbols = remember { DecimalFormatSymbols.getInstance() }
    val decimalSep = symbols.decimalSeparator
    val groupSep = symbols.groupingSeparator.let { if (it == ' ' || it == ' ') ' ' else it }
    val onKey: (Key) -> Unit = { state = CalculatorLogic.reduce(state, it) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val landscape = maxWidth > maxHeight
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Display(state, decimalSep, groupSep, Modifier.weight(1f).fillMaxHeight())
                    Keypad(decimalSep, onKey, Modifier.weight(1.2f).fillMaxHeight(), compact = true)
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Display(
                        state, decimalSep, groupSep,
                        Modifier
                            .fillMaxWidth()
                            .weight(0.9f)
                            .padding(horizontal = 12.dp)
                            .padding(top = 8.dp),
                    )
                    Keypad(
                        decimalSep, onKey,
                        Modifier
                            .fillMaxWidth()
                            .weight(1.6f)
                            .padding(12.dp),
                        compact = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun Display(state: CalcState, decimalSep: Char, groupSep: Char, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val shownExpression = DisplayFormat.format(state.expression, decimalSep, groupSep)
    val shownPreview = DisplayFormat.format(state.preview, decimalSep, groupSep)
    val motion = MaterialTheme.motionScheme
    val slowSpatial = motion.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val fastSpatial = motion.fastSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val slowEffects = motion.defaultEffectsSpec<Float>()
    val fastEffects = motion.fastEffectsSpec<Float>()

    Column(
        modifier
            .clip(RoundedCornerShape(40.dp))
            .background(colors.surfaceContainer)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    val text = state.preview.ifEmpty { state.expression }
                    if (text.isNotEmpty()) copyToClipboard(context, DisplayFormat.format(text, decimalSep, groupSep))
                },
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            )
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        AnimatedContent(
            targetState = shownExpression to state.justEvaluated,
            transitionSpec = {
                if (targetState.second && !initialState.second) {
                    // "=" pressed: the result slides up into place.
                    (slideInVertically(slowSpatial) { it / 2 } + fadeIn(slowEffects))
                        .togetherWith(slideOutVertically(slowSpatial) { -it / 2 } + fadeOut(fastEffects))
                } else {
                    fadeIn(androidx.compose.animation.core.snap()) togetherWith
                        fadeOut(androidx.compose.animation.core.snap())
                }
            },
            contentAlignment = Alignment.BottomEnd,
            label = "expression",
            modifier = Modifier.weight(1f, fill = false),
        ) { (text, _) ->
            BasicText(
                text = text.ifEmpty { "0" },
                style = TextStyle(
                    color = if (text.isEmpty()) colors.onSurfaceVariant.copy(alpha = 0.5f) else colors.onSurface,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.End,
                    fontSize = 76.sp,
                    lineHeight = 84.sp,
                ),
                autoSize = TextAutoSize.StepBased(minFontSize = 30.sp, maxFontSize = 76.sp, stepSize = 2.sp),
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.height(48.dp), contentAlignment = Alignment.CenterEnd) {
            val error = state.error
            val message = when (error) {
                Evaluator.ErrorKind.DIVIDE_BY_ZERO -> "Không thể chia cho 0"
                Evaluator.ErrorKind.OVERFLOW -> "Số quá lớn"
                Evaluator.ErrorKind.SYNTAX -> "Biểu thức không hợp lệ"
                null -> shownPreview
            }
            AnimatedContent(
                targetState = message to (error != null),
                transitionSpec = {
                    if (initialState.first.isEmpty()) {
                        (fadeIn(fastEffects) + slideInVertically(fastSpatial) { it / 3 }) togetherWith fadeOut(fastEffects)
                    } else {
                        fadeIn(fastEffects) togetherWith fadeOut(fastEffects)
                    }
                },
                contentAlignment = Alignment.CenterEnd,
                label = "preview",
            ) { (text, isError) ->
                BasicText(
                    text = text,
                    style = TextStyle(
                        color = if (isError) colors.error else colors.onSurfaceVariant,
                        fontSize = 36.sp,
                        textAlign = TextAlign.End,
                    ),
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 36.sp, stepSize = 2.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Kết quả", text))
    if (android.os.Build.VERSION.SDK_INT < 33) {
        Toast.makeText(context, "Đã sao chép", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun Keypad(decimalSep: Char, onKey: (Key) -> Unit, modifier: Modifier, compact: Boolean) {
    val rows = listOf(
        listOf(
            KeySpec(Key.Clear, "AC", KeyStyle.Clear, "Xoá tất cả"),
            KeySpec(Key.Parentheses, "( )", KeyStyle.Function, "Dấu ngoặc"),
            KeySpec(Key.Percent, "%", KeyStyle.Function, "Phần trăm"),
            KeySpec(Key.Operator(CalculatorLogic.DIVIDE), "÷", KeyStyle.Operator, "Chia"),
        ),
        digitRow('7', '8', '9', KeySpec(Key.Operator(CalculatorLogic.TIMES), "×", KeyStyle.Operator, "Nhân")),
        digitRow('4', '5', '6', KeySpec(Key.Operator(CalculatorLogic.MINUS), "−", KeyStyle.Operator, "Trừ")),
        digitRow('1', '2', '3', KeySpec(Key.Operator(CalculatorLogic.PLUS), "+", KeyStyle.Operator, "Cộng")),
        listOf(
            KeySpec(Key.Digit('0'), "0", KeyStyle.Digit, "0"),
            KeySpec(Key.Decimal, decimalSep.toString(), KeyStyle.Digit, "Dấu thập phân"),
            KeySpec(Key.Backspace, "", KeyStyle.Digit, "Xoá lùi"),
            KeySpec(Key.Equals, "=", KeyStyle.Equals, "Bằng"),
        ),
    )
    val gap = if (compact) 8.dp else 12.dp
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { spec ->
                    CalcButton(
                        spec = spec,
                        onClick = { onKey(spec.key) },
                        onLongClick = if (spec.key == Key.Backspace) ({ onKey(Key.Clear) }) else null,
                        fontSize = if (compact) 26.sp else 34.sp,
                    )
                }
            }
        }
    }
}

private fun digitRow(a: Char, b: Char, c: Char, op: KeySpec) = listOf(
    KeySpec(Key.Digit(a), a.toString(), KeyStyle.Digit, a.toString()),
    KeySpec(Key.Digit(b), b.toString(), KeyStyle.Digit, b.toString()),
    KeySpec(Key.Digit(c), c.toString(), KeyStyle.Digit, c.toString()),
    op,
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.CalcButton(
    spec: KeySpec,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    fontSize: TextUnit,
) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (spec.style) {
        KeyStyle.Digit -> colors.surfaceContainerHigh to colors.onSurface
        KeyStyle.Function -> colors.secondaryContainer to colors.onSecondaryContainer
        KeyStyle.Operator -> colors.primaryContainer to colors.onPrimaryContainer
        KeyStyle.Clear -> colors.tertiaryContainer to colors.onTertiaryContainer
        KeyStyle.Equals -> colors.primary to colors.onPrimary
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Material 3 Expressive shape morph: the pill squishes into a rounded square while pressed.
    val corner by animateFloatAsState(
        targetValue = if (pressed) 24f else 50f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "corner",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "scale",
    )
    val view = LocalView.current
    val shape = RoundedCornerShape(CornerSize(corner))

    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(container)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = content),
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onClick()
                },
                onLongClick = onLongClick?.let {
                    {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        it()
                    }
                },
            )
            .semantics { contentDescription = spec.description },
        contentAlignment = Alignment.Center,
    ) {
        if (spec.key == Key.Backspace) {
            Icon(BackspaceIcon, contentDescription = null, tint = content, modifier = Modifier.size(30.dp))
        } else {
            BasicText(
                text = spec.label,
                style = TextStyle(
                    color = content,
                    fontSize = if (spec.style == KeyStyle.Clear || spec.key == Key.Parentheses) fontSize * 0.75f else fontSize,
                    fontWeight = if (spec.style == KeyStyle.Digit) FontWeight.Normal else FontWeight.Medium,
                ),
            )
        }
    }
}

private val BackspaceIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Backspace",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = true,
    ).addPath(
        pathData = addPathNodes(
            "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15" +
                "c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM22,19H7.07L2.4,12l4.66,-7H22v14z" +
                "M10.41,17L14,13.41 17.59,17 19,15.59 15.41,12 19,8.41 17.59,7 14,10.59 10.41,7 " +
                "9,8.41 12.59,12 9,15.59z",
        ),
        fill = SolidColor(Color.Black),
    ).build()
}
