package spring

import com.erlis.tasktracker.UserPasswordEncoderListener
// Place your Spring DSL code here
beans = {
    userPasswordEncoderListener(UserPasswordEncoderListener)
    dbHealthIndicator(DataSourceHealthIndicator, ref('dataSource'))
}
