import { CallType } from '@prisma/client';
import { IsEnum, IsOptional, IsString, IsUUID } from 'class-validator';

export class InitiateCallDto {
  @IsOptional()
  @IsUUID()
  receiverId?: string;

  @IsOptional()
  @IsUUID()
  groupId?: string;

  @IsEnum(CallType)
  type: CallType = CallType.AUDIO;
}

export class JoinCallDto {
  @IsUUID()
  callId: string;
}

export class EndCallDto {
  @IsUUID()
  callId: string;
}

export class IceServerResponseDto {
  @IsString()
  urls: string | string[];

  @IsOptional()
  @IsString()
  username?: string;

  @IsOptional()
  @IsString()
  credential?: string;
}
