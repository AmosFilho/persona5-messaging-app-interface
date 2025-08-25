package com.example.persona5chatapp

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.persona5chatapp.ui.theme.CustomPink
import com.example.persona5chatapp.ui.theme.Persona5ChatAppTheme
import com.example.persona5chatapp.ui.theme.PersonaRed
import com.example.persona5chatapp.ui.theme.optimaNovaFontFamily
import kotlin.math.roundToInt
import kotlin.random.Random


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Persona5ChatAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val viewModel = viewModel<MainActivityViewModel>()
                    App(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}


@Composable
fun GreetingPreview() {
    Persona5ChatAppTheme {
        Greeting("Android")
    }
}

@Preview(showBackground = true)
@Composable
fun appPreview(){
    Persona5ChatAppTheme {
        App(modifier = Modifier.fillMaxSize())
    }
}

enum class Sender(
    @DrawableRes val image: Int,
    val color: Color,
    ){
    Ryuuji(R.drawable.p5_ryuji_sakamoto_im_icon, color = Color(0xFFF0EA40)),
    Ann(R.drawable.p5_ann_takamaki_im_icon, color = CustomPink),
    Yusuke(R.drawable.p5_yusuke_kitagawa_im_icon, color = Color(0xFF46ACC2)),
    Makoto(R.drawable.p5_makoto_niijima_im_icon, color = Color(0xFF2740B4)),
    Futaba(R.drawable.p5_futaba_sakura_im_icon, color= Color(0xFF4BEF05)),
    Haru(R.drawable.p5_haru_okumura_im_icon, color = Color(0xFFA858CB))

}

data class Message(
    val sender: Sender,
    val text: String,
)

data class LineCoordinates(
    val leftPoint: Offset,
    val rightPoint: Offset,
)

data class Entry(
    val message: Message,
    var lineCoordinates: LineCoordinates,
)

data class TranscriptUiState(
    val entries: List<Entry> = emptyList()
)

//Function used in the presentation, in this code was used similar logic inside the MessageRow
fun Modifier.drawConnectingLine(
    entry1: Entry,
    entry2: Entry?
): Modifier {
    if (entry2 == null) return this

    return drawWithCache {
        val linePath = Path()
        val topLeft = entry1.lineCoordinates.leftPoint
        val topRight = entry1.lineCoordinates.rightPoint
        val bottomLeft = entry2.lineCoordinates.leftPoint //+ bottomOffset
        val bottomRight = entry2.lineCoordinates.rightPoint //+ bottomOffset

        val shadowPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            alpha = (0.5f * 255).toInt()
            maskFilter = BlurMaskFilter(4.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
        }

        onDrawBehind {
            // monta o path
            with(linePath) {
                rewind()
                moveTo(topLeft.x, topLeft.y)           // canto superior esquerdo
                lineTo(topRight.x, topRight.y)         // canto superior direito
                lineTo(bottomRight.x, bottomRight.y)   // canto inferior direito
                lineTo(bottomLeft.x, bottomLeft.y)     // canto inferior esquerdo
                close()
            }

            // pontos de debug
            drawCircle(Color.Green, radius = 10f, center = entry1.lineCoordinates.leftPoint)
            drawCircle(Color.Blue, radius = 10f, center = entry1.lineCoordinates.rightPoint)
            drawCircle(Color.Black, radius = 10f, center = entry2.lineCoordinates.leftPoint)
            drawCircle(Color.White, radius = 10f, center = entry2.lineCoordinates.rightPoint)

            // desenha com Paint Android nativo (com blur)
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.BLACK
                    alpha = (0.5f * 255).toInt()
                    strokeWidth = 8f
                    style = android.graphics.Paint.Style.STROKE
                    strokeCap = android.graphics.Paint.Cap.ROUND
                    maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawPath(linePath.asAndroidPath(), paint)
            }

            // desenha path "puro" Compose
            drawPath(
                linePath,
                Color.Black,
                style = Fill
            )
        }
    }
}



interface LazyListItemInfo{
    val offset: Int
}

//Transform messages from a message List in entry by calculating and adding the lineCoordinates based in the line width
fun messagesToEntries(
    messages: List<Message>,
    avatarSize: Size,
    lineWidth: Float = 80f,             // largura da linha
    minShift: Float = 30f,               // deslocamento mínimo
    maxShift: Float = 50f,              // deslocamento máximo
    randomBetween: (Float, Float) -> Float = { min, max ->
        Random.nextFloat() * (max - min) + min
    }
): List<Entry> {
    return messages.mapIndexed { index, message ->
        val leftX = (avatarSize.width/2f) - (lineWidth / 2f)
        val rightX = leftX + lineWidth
        val y = avatarSize.height / 2f

        val direction = if (index % 2 == 0) 1f else -1f
        val horizontalShift = randomBetween(minShift, maxShift) * direction

        val lineCoordinates = LineCoordinates(
            leftPoint = Offset(leftX + horizontalShift, y),
            rightPoint = Offset(rightX + horizontalShift, y)
        )

        Entry(message, lineCoordinates)
    }
}


//The main function that renders the screen
@Composable
fun App(modifier: Modifier) {


    val viewModel = viewModel<MainActivityViewModel>()
    val uiState by viewModel.uiState.collectAsState()


    //Testar se dá pra retirar
    LaunchedEffect(uiState.entries) {
        // Garante nova recomposição depois da atualização das coords
        snapshotFlow { uiState.entries.map { it.lineCoordinates } }
            .collect {
                // apenas consumir já força recomposição
            }
    }
    val density = LocalDensity.current
    val avatarSize = with(density) { Size(64.dp.toPx(), 64.dp.toPx()) } // avatar 64.dp


    Box(modifier
        .fillMaxSize()
        .background(color = PersonaRed)
        .statusBarsPadding()
    ){
        Image(
            painter = painterResource(R.drawable.bg_splatter),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Column (Modifier.fillMaxSize()){
            Image(painter = painterResource(R.drawable.p5_im_icon),
                contentDescription = null,
                modifier = Modifier
                    .height(100 .dp)
                    .offset(x=8 .dp, y = (-4) .dp),
            )
            val listState = rememberLazyListState()
            LaunchedEffect(Unit)
            {
                viewModel.setMessages(viewModel.messages, avatarSize)
            }

            Box(modifier = Modifier.fillMaxSize())
            {
                LazyColumn (state = listState,
                    modifier = Modifier
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),

                    )
                {
                    items(uiState.entries.size)
                    { index ->
                        val entry = uiState.entries[index]
                        val proxEntry = uiState.entries.getOrNull(index + 1)
                        Box(
                            modifier = Modifier
                        ) {
                            MessageRow(entry = entry, proxEntry = proxEntry, generalViewModel = viewModel)
                        }
                    }
                }

            }



        }

    }

}

fun outerBoxPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(31.7.dp.toPx(), 3.1.dp.toPx())       // canto superior esquerdo
            lineTo(size.width, 0f)                      // canto superior direito
            lineTo(size.width - 23.dp.toPx(), size.height) // canto inferior direito
            lineTo(35f, size.height - 8.dp.toPx())       // canto inferior esquerdo
            close()
        }
    }
}
fun innerBoxPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(33.dp.toPx(), 7.7.dp.toPx())       // canto superior esquerdo
            lineTo(size.width -13.dp.toPx(), 3.7.dp.toPx())                      // canto superior direito
            lineTo(size.width - 25.7.dp.toPx(), size.height - 4.6.dp.toPx()) // canto inferior direito
            lineTo(20.4.dp.toPx(), size.height - 12.dp.toPx())       // canto inferior esquerdo
            close()
        }
    }
}

fun avatarBlackBoxPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(0f , size.height*0.19f)       // canto superior esquerdo
            lineTo(size.width * 0.95f , size.height*0.36f)                      // canto superior direito
            lineTo(size.width, size.height*0.75f) // canto inferior direito
            lineTo(size.width*0.2f , size.height)       // canto inferior esquerdo
            close()
        }
    }
}fun avatarWhiteBoxPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(size.width*0.12f , size.height*0.24f)       // canto superior esquerdo
            lineTo(size.width * 0.92f , size.height*0.38f)                      // canto superior direito
            lineTo(size.width*0.96f, size.height*0.72f) // canto inferior direito
            lineTo(size.width*0.3f , size.height*0.87f)       // canto inferior esquerdo
            close()
        }
    }
}fun avatarColoredBoxPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(size.width*0.16f , size.height*0.3f)       // canto superior esquerdo
            lineTo(size.width * 0.905f , size.height*0.39f)                      // canto superior direito
            lineTo(size.width*0.935f, size.height*0.7f) // canto inferior direito
            lineTo(size.width*0.32f , size.height*0.83f)       // canto inferior esquerdo
            close()
        }
    }
}fun avatarClipBoxPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(size.width*0.087f , size.height*0.05f)       // canto superior esquerdo
            lineTo(size.width * 1.1f , size.height*0.05f)                      // canto superior direito
            lineTo(size.width*1.1f, size.height*0.667f) // canto inferior direito
            lineTo(size.width*0.32f , size.height*0.83f)       // canto inferior esquerdo
            close()
        }
    }
}

fun whiteStemPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(17f , 85f)
            lineTo(47f, 56f)
            lineTo(47f, 68f)
            lineTo(97f, 56f)
            lineTo(97f, 97f)
            lineTo(33f, 97f)
            lineTo(30f, 85f)
            close()
        }
    }
}

fun blackStemPath(size: Size, density: Density): Path {
    return with(density) {
        Path().apply {
            moveTo(25f , 79f)
            lineTo(43f, 64f)
            lineTo(43f, 76f)
            lineTo(97f, 58f)
            lineTo(97f, 90f)
            lineTo(34f, 90f)
            lineTo(32f, 79f)
            close()
        }
    }
}

fun avatarClipShape(): Shape = GenericShape { size, density ->
    with(density) {
        moveTo(23.7f, size.height - 80f)
        lineTo(size.width - 8f, size.height - 80f)
        lineTo(size.width - 10f, size.height - 4.6f)
        lineTo(28.4f, size.height + 5f)
        close()
    }
}

@Composable
fun MessageRow(
    entry: Entry,
    proxEntry: Entry?,
    generalViewModel: MainActivityViewModel,
    modifier: Modifier = Modifier
) {
    Layout(
        content = {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .drawWithContent {
                        // Avatar estilizado
                        val pathOuter = avatarBlackBoxPath(size, this)
                        val pathInner = avatarWhiteBoxPath(size, this)
                        val pathColored = avatarColoredBoxPath(size, this)
                        drawPath(pathOuter, color = Color.Black)
                        drawPath(pathInner, color = Color.White)
                        drawPath(pathColored, color = entry.message.sender.color)

                        //Draw a circle in the center of avatar for Debug
                        //val center = Offset(size.width / 2f, size.height / 2f)
                        //drawCircle(Color.Yellow, 8.dp.toPx(), center)

                        // Clipa e desenha o avatar real
                        val clip = avatarClipBoxPath(size, this)
                        clipPath(clip) {
                            this@drawWithContent.drawContent()
                        }
                    }
            ) {
                Image(
                    painter = painterResource(entry.message.sender.image),
                    contentDescription = null,
                    modifier = Modifier
                        .matchParentSize()
                        .scale(0.8f)
                        .offset(x = 6.dp, y = (-4).dp)
                )
            }

            Text(
                text = entry.message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontFamily = optimaNovaFontFamily,
                modifier = Modifier
                    .drawBehind {
                        drawPath(whiteStemPath(size, this), Color.White)
                        drawPath(outerBoxPath(size, this), Color.White)
                        drawPath(blackStemPath(size, this), Color.Black)
                        drawPath(innerBoxPath(size, this), Color.Black)
                    }
                    .padding(40.dp, 20.dp)
            )
        },
        modifier = modifier.drawBehind {
            // Aqui a linha é desenhada atrás de TODO o conteúdo
            proxEntry?.let { next ->
                val topLeft = entry.lineCoordinates.leftPoint
                val topRight = entry.lineCoordinates.rightPoint

                // centro do avatar da proxEntry deslocado para baixo
                val bottomY = size.height + (96.dp.toPx() / 2f)
                val bottomLeft = Offset(next.lineCoordinates.leftPoint.x, bottomY)
                val bottomRight = Offset(next.lineCoordinates.rightPoint.x, bottomY)

                val linePath = Path().apply {
                    moveTo(topLeft.x, topLeft.y)
                    lineTo(topRight.x, topRight.y)
                    lineTo(bottomRight.x, bottomRight.y)
                    lineTo(bottomLeft.x, bottomLeft.y)
                    close()
                }

                // sombra Android
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.BLACK
                        alpha = (0.5f * 255).toInt()
                        style = android.graphics.Paint.Style.FILL
                        maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawPath(linePath.asAndroidPath(), paint)
                }

                // path puro Compose
                drawPath(linePath, Color.Black, style = Fill)
            }
        }
    ) { (avatarMeasurable, textMeasurable), constraints ->
        val avatarPlaceable = avatarMeasurable.measure(constraints)
        val textMaxWidth =
            constraints.maxWidth - avatarPlaceable.width + 18.dp.toPx().roundToInt()
        val textPlaceable = textMeasurable.measure(constraints.copy(maxWidth = textMaxWidth))

        val width = avatarPlaceable.width + textPlaceable.width - 18.dp.toPx().roundToInt()
        val height = maxOf(avatarPlaceable.height, textPlaceable.height)

        layout(width, height) {
            val textBoxOverlap = 18.dp.toPx().roundToInt()

            avatarPlaceable.place(0, 0)

            val textBoxX = avatarPlaceable.width - textBoxOverlap
            val textBoxY =
                if (textPlaceable.height > avatarPlaceable.height) 0
                else height - textPlaceable.height
            textPlaceable.place(textBoxX, textBoxY)

            // Atualiza o Y da entry (centro do avatar)
            val centerY = avatarPlaceable.height / 2f
            val leftX = entry.lineCoordinates.leftPoint.x
            val rightX = entry.lineCoordinates.rightPoint.x

            generalViewModel.updateEntryCoordinates(
                entry,
                LineCoordinates(
                    leftPoint = Offset(leftX, centerY),
                    rightPoint = Offset(rightX, centerY)
                )
            )
        }
    }
}

//Functions for debug the coordinates of the entries
@Composable
fun DebugLineCoordinates(entry: Entry, modifier: Modifier = Modifier, color1: Color, color2: Color) {

    Canvas(modifier = modifier.fillMaxSize()) {
        val left = entry.lineCoordinates.leftPoint
        val right = entry.lineCoordinates.rightPoint

        drawCircle(
            color = color1,
            radius = 8f,
            center = left
        )
        drawCircle(
            color = color2,
            radius = 8f,
            center = right
        )
    }
}

@Composable
fun HorizontalCenterDebugCircle(modifier: Modifier = Modifier) {
    var centerX by remember { mutableStateOf(0f) }
    var centerY by remember { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInParent()
                centerX = (bounds.left + bounds.right) / 2f
                centerY = (bounds.top + bounds.bottom) / 2f
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.Yellow,
                radius = 10f,
                center = Offset(centerX, centerY)
            )
        }
    }
}
