import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { ScheduleModule } from '@nestjs/schedule';
import { AppController } from './app.controller';
import { AppService } from './app.service';
import { FirebaseModule } from './firebase/firebase.module';
import { CacheModule } from './cache/cache.module';
import { EventModule } from './event/event.module';
import { AuthModule } from './auth/auth.module';
import { UserModule } from './user/user.module';
import { QrCodeModule } from './qr-code/qr-code.module';
import { GroupModule } from './group/group.module';
import { MessageModule } from './message/message.module';
import { StorageModule } from './storage/storage.module';
import { FriendModule } from './friend/friend.module';
import { ContactModule } from './contact/contact.module';
import { AgentModule } from './agent/agent.module';
import { DashboardModule } from './dashboard/dashboard.module';
import { PostModule } from './post/post.module';
import { CallModule } from './call/call.module';

@Module({
  imports: [
    ConfigModule.forRoot({
      isGlobal: true,
    }),
    ScheduleModule.forRoot(),
    FirebaseModule,
    CacheModule,
    EventModule,
    AuthModule,
    UserModule,
    QrCodeModule,
    GroupModule,
    MessageModule,
    StorageModule,
    FriendModule,
    ContactModule,
    AgentModule,
    DashboardModule,
    PostModule,
    CallModule,
  ],
  controllers: [AppController],
  providers: [AppService],
})
export class AppModule {}
