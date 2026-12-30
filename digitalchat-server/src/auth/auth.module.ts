import { Global, Module } from '@nestjs/common';
import { AuthController } from './auth.controller';
import { AuthService } from './auth.service';
import { AuthGateway } from './auth.gateway';
import { AuthGuard } from './guards/auth.guard';
import { AdminGuard } from './guards/admin.guard';
import { WsJwtGuard } from './guards/ws-jwt.guard';

@Global()
@Module({
  controllers: [AuthController],
  providers: [AuthService, AuthGateway, AuthGuard, AdminGuard, WsJwtGuard],
  exports: [AuthService, AuthGuard, AdminGuard, WsJwtGuard],
})
export class AuthModule {}
