import { Module } from '@nestjs/common';
import { QrCodeController } from './qr-code.controller';
import { QrCodeService } from './qr-code.service';
import { QrCodeGateway } from './qr-code.gateway';
import { QrCodeCleanupService } from './qr-code.cleanup';

@Module({
  controllers: [QrCodeController],
  providers: [QrCodeService, QrCodeGateway, QrCodeCleanupService],
  exports: [QrCodeService],
})
export class QrCodeModule {}
