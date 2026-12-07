package com.example.mathsquiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.mathsquiz.ui.theme.MathsquizTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random
import android.media.MediaPlayer
import androidx.compose.ui.platform.LocalContext
import com.example.mathsquiz.R

// A question and its correct answer
data class Question(val text: String, val answer: Int)

// Makes a random question using whole numbers 1-12, never a negative answer
fun makeQuestion(): Question {
    return when (Random.nextInt(4)) {
        0 -> {
            val a = Random.nextInt(1, 13)
            val b = Random.nextInt(1, 13)
            Question("$a + $b", a + b)
        }
        1 -> {
            var a = Random.nextInt(1, 13)
            var b = Random.nextInt(1, 13)
            if (b > a) { val t = a; a = b; b = t } // swap so the answer isn't negative
            Question("$a - $b", a - b)
        }
        2 -> {
            val a = Random.nextInt(1, 13)
            val b = Random.nextInt(1, 13)
            Question("$a × $b", a * b)
        }
        else -> {
            val a = Random.nextInt(1, 13)
            val divisors = (1..12).filter { a % it == 0 } // only numbers that divide exactly
            val b = divisors.random()
            Question("$a ÷ $b", a / b)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MathsquizTheme {
                MathsQuizApp()
            }
        }
    }
}

@Composable
fun MathsQuizApp() {
    var screen by remember { mutableStateOf("home") }
    var level by remember { mutableIntStateOf(0) }
    var finalScore by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE3F2FD))
            .systemBarsPadding()
            .padding(24.dp)
    ) {
        when (screen) {
            "home" -> HomeScreen(onPlay = { screen = "levels" })
            "levels" -> LevelScreen(onPick = { picked ->
                level = picked
                screen = "quiz"
            })
            "quiz" -> QuizScreen(level = level, onFinished = { s ->
                finalScore = s
                screen = "results"
            })
            else -> ResultsScreen(score = finalScore, onReplay = { screen = "levels" })
        }
    }
}

@Composable
fun BigButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(72.dp)
    ) {
        Text(text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HomeScreen(onPlay: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Maths Quiz", fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(48.dp))
        BigButton("Play", onPlay)
    }
}

@Composable
fun LevelScreen(onPick: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Choose a level", fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))
        BigButton("Level 0 - No timer") { onPick(0) }
        Spacer(Modifier.height(24.dp))
        BigButton("Level 1 - 20 seconds") { onPick(1) }
        Spacer(Modifier.height(24.dp))
        BigButton("Level 2 - 10 seconds") { onPick(2) }
    }
}

@Composable
fun QuizScreen(level: Int, onFinished: (Int) -> Unit) {
    val timeLimit = when (level) { 1 -> 20; 2 -> 10; else -> 0 }
    val context = LocalContext.current

    fun playSound(resId: Int) {
        val player = MediaPlayer.create(context, resId)
        player.setOnCompletionListener { it.release() }
        player.start()
    }


    var questionNumber by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var question by remember { mutableStateOf(makeQuestion()) }
    var input by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") } // "", "correct" or "wrong"
    var timeLeft by remember { mutableIntStateOf(timeLimit) }
    var message by remember { mutableStateOf("") }

    // Countdown timer (only runs on levels 1 and 2). Restarts for every new question.
    LaunchedEffect(questionNumber) {
        if (timeLimit > 0) {
            timeLeft = timeLimit
            while (timeLeft > 0 && feedback == "") {
                delay(1000)
                if (feedback == "") timeLeft--
            }
            if (timeLeft == 0 && feedback == "") {
                message = "✗ Time's up! The answer was ${question.answer}"
                playSound(R.raw.wrong)
                feedback = "wrong"
            }
        }
    }

    // After showing right/wrong for a moment, move on to the next question or finish
    LaunchedEffect(feedback) {
        if (feedback != "") {
            delay(1500)
            if (questionNumber == 10) {
                onFinished(score)
            } else {
                questionNumber++
                question = makeQuestion()
                input = ""
                message = ""
                feedback = ""
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Question $questionNumber/10", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("SCORE: $score", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (level > 0) {
                Text("Timer: $timeLeft", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(48.dp))
        Text("${question.text} = ?", fontSize = 56.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 4) input = it },
            enabled = feedback == "",
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        BigButton("Answer") {
            if (feedback == "") {
                val typed = input.toIntOrNull()
                if (typed == null) {
                    message = "Please type an answer"   // validation: empty box
                } else if (typed == question.answer) {
                    score++
                    message = "✓ Correct!"
                    playSound(R.raw.correct)
                    feedback = "correct"
                } else {
                    message = "✗ Wrong! The answer was ${question.answer}"
                    playSound(R.raw.wrong)
                    feedback = "wrong"
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = message,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = when (feedback) {
                "correct" -> Color(0xFF2E7D32)
                "wrong" -> Color(0xFFC62828)
                else -> Color.Black
            }
        )
    }
}

@Composable
fun ResultsScreen(score: Int, onReplay: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Congrats! You completed the quiz!",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Text("SCORE: $score/10", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(48.dp))
        BigButton("Replay", onReplay)
    }
}