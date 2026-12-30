import {
  Body,
  Controller,
  Get,
  Param,
  ParseIntPipe,
  ParseUUIDPipe,
  Post,
  Query,
  Request,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { AuthGuard } from '../auth/guards/auth.guard';
import { CallService } from './call.service';
import { EndCallDto, InitiateCallDto, JoinCallDto } from './dto/call.dto';

@ApiTags('calls')
@ApiBearerAuth()
@UseGuards(AuthGuard)
@Controller('calls')
export class CallController {
  constructor(private readonly callService: CallService) {}

  @Post()
  initiate(@Request() req: { user: { sub: string } }, @Body() dto: InitiateCallDto) {
    return this.callService.initiateCall(req.user.sub, dto);
  }

  @Post('join')
  join(@Request() req: { user: { sub: string } }, @Body() dto: JoinCallDto) {
    return this.callService.joinCall(req.user.sub, dto.callId);
  }

  @Post('end')
  end(@Request() req: { user: { sub: string } }, @Body() dto: EndCallDto) {
    return this.callService.endCall(req.user.sub, dto.callId);
  }

  @Post(':callId/reject')
  reject(
    @Request() req: { user: { sub: string } },
    @Param('callId', new ParseUUIDPipe()) callId: string,
  ) {
    return this.callService.rejectCall(req.user.sub, callId);
  }

  @Get('history')
  history(
    @Request() req: { user: { sub: string } },
    @Query('limit', new ParseIntPipe({ optional: true })) limit?: number,
  ) {
    return this.callService.getCallHistory(req.user.sub, limit ?? 50);
  }

  @Get('ice-servers')
  iceServers() {
    return { iceServers: this.callService.getIceServers() };
  }
}
