package spring

import com.erlis.tasktracker.UserPasswordEncoderListener
import org.springframework.boot.jdbc.health.DataSourceHealthIndicator
// Place your Spring DSL code here
beans = {
    userPasswordEncoderListener(UserPasswordEncoderListener)
    dbHealthIndicator(DataSourceHealthIndicator, ref('dataSource'))
}
