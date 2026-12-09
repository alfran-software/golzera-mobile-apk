
package com.alfran.golzera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GolzeraApp()
        }
    }
}

private val Navy = Color(0xFF1D3152)
private val Orange = Color(0xFFE86116)
private val LightBlue = Color(0xFFBCCBD8)

@Composable
fun GolzeraApp() {

    MaterialTheme {

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Navy
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = "GOLZERA",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )

                Text(
                    text = "MOBILE",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange,
                    letterSpacing = 6.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "PRODUÇÃO ESPORTIVA",
                    fontSize = 12.sp,
                    color = LightBlue,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(55.dp))

                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(55.dp)
                ) {

                    Text(
                        text = "EM BREVE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(65.dp))

                Text(
                    text = "ALFRAN SOFTWARE",
                    color = LightBlue,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}
